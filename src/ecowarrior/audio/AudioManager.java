package ecowarrior.audio;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * File: AudioManager.java — Kelas AudioManager.
 * Peran: Layanan pendukung audio, bukan lapisan MVP.
 *
 * Menerima permintaan musik dan efek dari Presenter. Mengelola Clip pada satu
 * worker agar pemuatan, playback, dan pelepasan resource tidak menahan EDT.
 */
public final class AudioManager {
    /** Konteks musik yang dipilih Presenter saat berpindah antara menu dan gameplay. */
    public enum Music { MENU, BATTLE }

    /** Efek singkat yang dapat dipicu Presenter tanpa mengetahui nama atau format berkas. */
    public enum Effect {
        BUTTON(Sound.BUTTON),
        WARRIOR_SHOOT(Sound.WARRIOR_SHOOT),
        WARRIOR_DEATH(Sound.WARRIOR_DEATH),
        DESTROYER_DEATH(Sound.DESTROYER_DEATH),
        DESTROYER_IGNITE(Sound.DESTROYER_IGNITE),
        FIRE_EXTINGUISHED(Sound.FIRE_EXTINGUISHED);

        private final Sound sound;

        Effect(Sound sound) {
            this.sound = sound;
        }
    }

    private enum Sound {
        MENU("bgm/menu_bgm.wav", -13f),
        BATTLE("bgm/battle_bgm.wav", -16f),
        FIRE_AMBIENCE("sfx/environtment/fire_burning.wav", -22f),
        BUTTON("sfx/ui/button_click.wav", -7f),
        WARRIOR_SHOOT("sfx/warrior/warrior_shoot.wav", -7f),
        WARRIOR_DEATH("sfx/warrior/warrior_death.wav", -7f),
        DESTROYER_DEATH("sfx/destroyer/destroyer_death.wav", -7f),
        DESTROYER_IGNITE("sfx/destroyer/destroyer_ignite.wav", -13f),
        FIRE_EXTINGUISHED("sfx/environtment/fire_extinguishing.wav", -7f),
        GAME_OVER_MAIN("sfx/gameover/gameover_main.wav", -7f),
        GAME_OVER_MEME("sfx/gameover/gameover_meme.wav", -7f);

        private final String relativePath;
        private final float gainDb;

        Sound(String relativePath, float gainDb) {
            this.relativePath = relativePath;
            this.gainDb = gainDb;
        }
    }

    private static final Logger LOGGER = Logger.getLogger(AudioManager.class.getName());
    private static final int MAX_QUEUED_EFFECTS = 12;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(
            task -> new Thread(task, "EcoWarrior-Audio"));
    // Clip umum dapat dipakai ulang. Clip Game Over dipisahkan dan ditutup setelah selesai.
    private final EnumMap<Sound, Clip> clips = new EnumMap<>(Sound.class);
    private final EnumMap<Sound, Clip> gameOverClips = new EnumMap<>(Sound.class);
    private final Path assetRoot;
    private final ClipLoader loader;
    private Music currentMusic;
    private boolean ambienceActive;
    // Kunci pada instance melindungi status tutup dan jumlah efek tertunda dari thread pemanggil.
    private boolean closing;
    private int queuedEffects;

    @FunctionalInterface
    interface ClipLoader {
        Clip load(Path path) throws IOException, UnsupportedAudioFileException, LineUnavailableException;
    }

    /** Menggunakan direktori audio proyek dan pembaca Clip dari Java Sound. */
    public AudioManager() {
        this(Path.of("eco_warrior_assets", "assets", "audio"), AudioManager::openClip);
    }

    AudioManager(Path assetRoot, ClipLoader loader) {
        this.assetRoot = assetRoot;
        this.loader = loader;
    }

    /** Menjadwalkan perpindahan musik pada worker audio, bukan di thread pemanggil. */
    public synchronized void setMusic(Music music) {
        if (!closing) {
            worker.execute(() -> switchMusic(music));
        }
    }

    /**
     * Menjadwalkan efek sekali putar. Efek gameplay hanya diputar saat musik battle aktif;
     * efek tombol dapat diputar di menu. Permintaan baru dilewati jika antrean efek penuh.
     */
    public synchronized void play(Effect effect) {
        if (closing || queuedEffects >= MAX_QUEUED_EFFECTS) {
            return;
        }
        queuedEffects++;
        worker.execute(() -> {
            try {
                if (effect == Effect.BUTTON || currentMusic == Music.BATTLE) {
                    start(effect.sound, false);
                }
            } finally {
                synchronized (this) {
                    queuedEffects--;
                }
            }
        });
    }

    /** Meminta perubahan suara latar api berdasarkan ada tidaknya api aktif selama battle. */
    public synchronized void setFireAmbience(boolean active) {
        if (!closing) {
            worker.execute(() -> updateAmbience(active && currentMusic == Music.BATTLE));
        }
    }

    /** Menghentikan musik dan efek lama, lalu memulai dua Clip Game Over secara independen tanpa musik menu. */
    public synchronized void playGameOver() {
        if (!closing) {
            worker.execute(() -> {
                stopAll();
                // Siapkan kedua channel sebelum start agar pemuatan file tidak memisahkan onset.
                Clip main = prepareGameOverClip(Sound.GAME_OVER_MAIN);
                Clip meme = prepareGameOverClip(Sound.GAME_OVER_MEME);
                startGameOverClip(Sound.GAME_OVER_MAIN, main);
                startGameOverClip(Sound.GAME_OVER_MEME, meme);
            });
        }
    }

    private Clip prepareGameOverClip(Sound sound) {
        Clip clip = load(sound);
        if (clip != null) {
            gameOverClips.put(sound, clip);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    releaseFinishedGameOverClip(sound, clip);
                }
            });
        }
        return clip;
    }

    private void startGameOverClip(Sound sound, Clip clip) {
        if (clip != null) {
            try {
                clip.start();
            } catch (IllegalArgumentException | IllegalStateException e) {
                LOGGER.log(Level.WARNING, "Playback audio tidak tersedia: " + sound, e);
                releaseGameOverClip(sound, clip);
            }
        }
    }

    private synchronized void releaseFinishedGameOverClip(Sound sound, Clip clip) {
        if (!closing) {
            worker.execute(() -> releaseGameOverClip(sound, clip));
        }
    }

    private void releaseGameOverClip(Sound sound, Clip clip) {
        // Event STOP lama tidak boleh menutup channel dari sesi baru.
        if (gameOverClips.remove(sound, clip)) {
            clip.close();
        }
    }

    private void closeGameOverClips() {
        for (Clip clip : gameOverClips.values()) {
            clip.close();
        }
        gameOverClips.clear();
    }

    /** Menjadwalkan penghentian semua audio tanpa menutup worker atau cache Clip umum. */
    public synchronized void silence() {
        if (!closing) {
            worker.execute(this::stopAll);
        }
    }

    /** Quit boleh menyelesaikan bunyi klik singkat; semua track lain berhenti lebih dulu. */
    public synchronized void close(boolean playQuitClick, Runnable afterClose) {
        if (closing) {
            return;
        }
        closing = true;
        worker.execute(() -> {
            stopAll();
            Clip click = playQuitClick ? start(Sound.BUTTON, false) : null;
            long tail = click == null ? 0 : Math.min(click.getMicrosecondLength(), 250_000);
            worker.schedule(() -> {
                try {
                    for (Clip clip : clips.values()) {
                        if (clip != null) {
                            clip.close();
                        }
                    }
                } finally {
                    clips.clear();
                    worker.shutdown();
                    afterClose.run();
                }
            }, tail, TimeUnit.MICROSECONDS);
        });
    }

    // Masuk battle menutup sisa efek Game Over; masuk menu tidak menutup kedua efek tersebut.
    private void switchMusic(Music music) {
        if (music == currentMusic) {
            return;
        }
        if (currentMusic != null) {
            stop(musicSound(currentMusic));
        }
        if (music != Music.BATTLE) {
            updateAmbience(false);
            stop(Sound.DESTROYER_IGNITE);
        } else {
            closeGameOverClips();
        }
        currentMusic = music;
        start(musicSound(music), true);
    }

    private Sound musicSound(Music music) {
        return music == Music.MENU ? Sound.MENU : Sound.BATTLE;
    }

    private void updateAmbience(boolean active) {
        if (active == ambienceActive) {
            return;
        }
        ambienceActive = active;
        if (active) {
            start(Sound.FIRE_AMBIENCE, true);
        } else {
            stop(Sound.FIRE_AMBIENCE);
        }
    }

    private void stopAll() {
        closeGameOverClips();
        for (Sound sound : clips.keySet()) {
            stop(sound);
        }
        ambienceActive = false;
        currentMusic = null;
    }

    private void stop(Sound sound) {
        Clip clip = clips.get(sound);
        if (clip != null) {
            try {
                clip.stop();
            } catch (IllegalStateException e) {
                LOGGER.log(Level.FINE, "Clip sudah tidak aktif: " + sound, e);
            }
        }
    }

    private Clip start(Sound sound, boolean loop) {
        if (!clips.containsKey(sound)) {
            clips.put(sound, load(sound));
        }
        Clip clip = clips.get(sound);
        if (clip == null) {
            return null;
        }
        try {
            stop(sound);
            clip.setFramePosition(0);
            if (loop) {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            } else {
                clip.start();
            }
            return clip;
        } catch (IllegalArgumentException | IllegalStateException e) {
            LOGGER.log(Level.WARNING, "Playback audio tidak tersedia: " + sound, e);
            clips.put(sound, null);
            clip.close();
            return null;
        }
    }

    private Clip load(Sound sound) {
        Path path = assetRoot.resolve(sound.relativePath);
        Clip clip = null;
        try {
            clip = loader.load(path);
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                gain.setValue(Math.max(gain.getMinimum(), Math.min(sound.gainDb, gain.getMaximum())));
            }
            return clip;
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException | IllegalArgumentException e) {
            if (clip != null) {
                clip.close();
            }
            LOGGER.log(Level.WARNING, "Audio tidak tersedia: {0} ({1})", new Object[]{path, e.getMessage()});
            return null;
        }
    }

    // Konversi stream ke PCM 16-bit untuk Clip; stream berkas ditutup setelah isi dimuat.
    private static Clip openClip(Path path)
            throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(path.toFile())) {
            AudioFormat input = audio.getFormat();
            AudioFormat pcm = new AudioFormat(input.getSampleRate(), 16, input.getChannels(), true, false);
            try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, audio)) {
                Clip clip = AudioSystem.getClip();
                try {
                    clip.open(decoded);
                    return clip;
                } catch (IOException | LineUnavailableException | RuntimeException e) {
                    clip.close();
                    throw e;
                }
            }
        }
    }
}
