package ecowarrior.presenter;

import ecowarrior.audio.AudioManager;
import ecowarrior.audio.AudioManager.Effect;
import ecowarrior.audio.AudioManager.Music;
import ecowarrior.map.ArenaTheme;
import ecowarrior.model.AchievementStore;
import ecowarrior.model.ArenaRules;
import ecowarrior.model.GameEvent;
import ecowarrior.model.GameSnapshot;
import ecowarrior.model.GameSimulation;
import ecowarrior.view.AppViewContract;
import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingUtilities;

/**
 * File: GamePresenter.java — Kelas GamePresenter.
 * Peran: Presenter — koordinator sesi permainan.
 *
 * Menerima input lewat GameActions, memanggil GameSimulation, lalu mengirim
 * snapshot dan transisi layar melalui AppViewContract. Fase sesi diubah di EDT;
 * simulasi, pemutaran audio, dan penyimpanan hasil memakai worker masing-masing.
 */
public class GamePresenter implements GameActions, GameSessionControl {
    private static final Logger LOGGER = Logger.getLogger(GamePresenter.class.getName());
    public static final int DEFAULT_TILE_SIZE_PIXELS = ArenaTheme.TILE;

    // Status SAVING mencegah penyimpanan ganda; RETURNING menunggu pembaruan leaderboard.
    private enum Phase {
        MENU, PLAYING, SAVING, RESULTS, RETURNING, CLOSED
    }

    private final AppViewContract view;
    private final GameSimulation gameWorld;
    private final AchievementStore achievementModel;
    private final AudioManager audio;
    // Meminta MenuPresenter memuat ulang leaderboard dan menjalankan callback setelah tabel diperbarui.
    private final Consumer<Runnable> refreshLeaderboard;
    private final int tileSizePixels;
    private final RandomGenerator themeRandom;
    private final Function<ArenaTheme, ArenaRules> rulesForTheme;

    private volatile Phase phase = Phase.MENU;
    private volatile Session session;
    // Diakses hanya di EDT, termasuk saat worker simpan mengirim hasil.
    private boolean closeRequested;
    private boolean quitClicked;

    private final class Session {
        final String username;
        final GameLoop loop;
        // Membatasi satu pembaruan snapshot yang menunggu giliran EDT untuk sesi ini.
        final AtomicBoolean renderPending = new AtomicBoolean();
        boolean saved;
        boolean fireAmbience;  // Hanya dibaca dan ditulis oleh loop sesi ini.

        Session(String username) {
            this.username = username;
            loop = new GameLoop(gameWorld, () -> onLoopTick(this));
        }
    }

    public GamePresenter(AppViewContract view, GameSimulation gameWorld, AchievementStore achievementModel,
            Consumer<Runnable> refreshLeaderboard, AudioManager audio) {
        this(view, gameWorld, achievementModel, refreshLeaderboard, audio, DEFAULT_TILE_SIZE_PIXELS);
    }

    public GamePresenter(AppViewContract view, GameSimulation gameWorld, AchievementStore achievementModel,
            Consumer<Runnable> refreshLeaderboard, AudioManager audio, int tileSizePixels) {
        this(view, gameWorld, achievementModel, refreshLeaderboard, audio, tileSizePixels,
                RandomGenerator.getDefault(), theme -> ArenaRules.OPEN);
    }

    public GamePresenter(AppViewContract view, GameSimulation gameWorld, AchievementStore achievementModel,
            Consumer<Runnable> refreshLeaderboard, AudioManager audio, int tileSizePixels,
            RandomGenerator themeRandom, BiPredicate<Integer, Integer> grassEligible) {
        this(view, gameWorld, achievementModel, refreshLeaderboard, audio, tileSizePixels, themeRandom,
                theme -> new ArenaRules(ArenaRules.OPEN.blocked(), grassEligible));
    }

    /**
     * Menerima kontrak View, Model, dan fungsi pemuatan leaderboard dari titik perakitan aplikasi.
     * Ukuran tile memetakan klik piksel logis; generator dan fungsi aturan memilih layout sesi.
     */
    public GamePresenter(AppViewContract view, GameSimulation gameWorld, AchievementStore achievementModel,
            Consumer<Runnable> refreshLeaderboard, AudioManager audio, int tileSizePixels,
            RandomGenerator themeRandom, Function<ArenaTheme, ArenaRules> rulesForTheme) {
        this.view = Objects.requireNonNull(view, "View tidak boleh null");
        this.gameWorld = Objects.requireNonNull(gameWorld, "GameWorld tidak boleh null");
        this.achievementModel = Objects.requireNonNull(achievementModel, "AchievementModel tidak boleh null");
        this.audio = Objects.requireNonNull(audio, "AudioManager tidak boleh null");
        this.refreshLeaderboard = Objects.requireNonNull(refreshLeaderboard, "Pemuatan leaderboard tidak boleh null");
        if (tileSizePixels <= 0) {
            throw new IllegalArgumentException("Ukuran tile harus lebih besar dari 0");
        }
        this.tileSizePixels = tileSizePixels;
        this.themeRandom = Objects.requireNonNull(themeRandom);
        this.rulesForTheme = Objects.requireNonNull(rulesForTheme);
    }

    /** Memulai sesi dari menu dengan username yang disiapkan MenuPresenter. Tidak membuat record database. */
    @Override
    public void startGame(String rawUsername) {
        runOnEdt(() -> {
            if (phase != Phase.MENU) {
                return;
            }
            String username = rawUsername == null ? "" : rawUsername.trim();
            if (username.isEmpty()) {
                view.showErrorMessage("Username tidak valid untuk memulai permainan.");
                return;
            }
            beginSession(username);
        });
    }

    /** Memulai sesi baru dengan username lama hanya jika penyimpanan sesi sebelumnya berhasil. */
    @Override
    public void onPlayAgainClicked() {
        runOnEdt(() -> {
            if (phase == Phase.RESULTS && session.saved) {
                audio.play(Effect.BUTTON);
                beginSession(session.username);
            }
        });
    }

    /** Keluar dari layar hasil dan menunggu leaderboard dimuat sebelum menampilkan menu. */
    @Override
    public void onMainMenuClicked() {
        runOnEdt(() -> {
            if (phase == Phase.RESULTS) {
                audio.play(Effect.BUTTON);
                view.showGameOverMenuLoading();
                returnToMenu();
            }
        });
    }

    /** Mereset Model dan menampilkan snapshot awal sebelum mulai menjalankan worker sesi. */
    private void beginSession(String username) {
        // Generator tema terpisah dari simulasi; resize dan render tidak mengundi ulang tema.
        ArenaTheme theme = ArenaTheme.select(themeRandom);
        gameWorld.resetWorld(rulesForTheme.apply(theme));
        GameSnapshot initialSnapshot = gameWorld.createSnapshot();
        session = new Session(username);
        phase = Phase.PLAYING;
        audio.setMusic(Music.BATTLE);
        view.setArenaTheme(theme);
        view.setActiveUsername(username);
        view.renderGame(initialSnapshot);
        view.showGame();
        session.loop.startLoop();
    }

    /** Mengubah piksel logis menjadi indeks petak. Mengembalikan true bila tembakan berhasil dibuat. */
    public boolean onArenaClicked(int pixelX, int pixelY) {
        if (pixelX < 0 || pixelY < 0) {
            return false;
        }
        return onArenaCellClicked(pixelX / tileSizePixels, pixelY / tileSizePixels);
    }

    /** Meneruskan petak yang dipetakan oleh View. Efek tembakan hanya dipicu jika Model menerima serangan. */
    @Override
    public boolean onArenaCellClicked(int col, int row) {
        if (phase != Phase.PLAYING || col < 0 || row < 0 || col >= ArenaTheme.COLS || row >= ArenaTheme.ROWS) {
            return false;
        }
        boolean fired = gameWorld.commandAttackAt(col, row);
        if (fired) {
            audio.play(Effect.WARRIOR_SHOOT);
        }
        return fired;
    }

    /** Callback worker: baca event tiap tick, tetapi batasi snapshot yang mengantre di EDT. */
    private void onLoopTick(Session source) {
        if (phase != Phase.PLAYING || session != source) {
            return;
        }
        publishGameAudio(source);
        if (!source.renderPending.compareAndSet(false, true)) {
            return;
        }
        GameSnapshot snapshot = gameWorld.createSnapshot();
        // Periksa kembali identitas sesi di EDT karena pemain dapat keluar ketika snapshot masih mengantre.
        SwingUtilities.invokeLater(() -> {
            try {
                if (phase != Phase.PLAYING || session != source) {
                    return;
                }
                if (snapshot.isGameOver()) {
                    finishSession(true);
                } else {
                    view.renderGame(snapshot);
                }
            } finally {
                source.renderPending.set(false);
            }
        });
    }

    // Efek sekali putar berasal dari kejadian Model; ambience berubah saat ada atau tidaknya api berubah.
    private void publishGameAudio(Session source) {
        for (GameEvent event : gameWorld.drainEvents()) {
            audio.play(switch (event) {
                case WARRIOR_DIED -> Effect.WARRIOR_DEATH;
                case DESTROYER_DEFEATED -> Effect.DESTROYER_DEATH;
                case IGNITION_STARTED -> Effect.DESTROYER_IGNITE;
                case FIRE_EXTINGUISHED -> Effect.FIRE_EXTINGUISHED;
            });
        }
        boolean hasFire = gameWorld.getActiveFireCount() > 0;
        if (hasFire != source.fireAmbience) {
            source.fireAmbience = hasFire;
            audio.setFireAmbience(hasFire);
        }
    }

    /** Meminta penyelesaian sesi aktif menuju menu, tanpa membuka layar Game Over. */
    @Override
    public void onSpacePressed() {
        runOnEdt(() -> finishSession(false));
    }

    @Override
    public void onWindowClosing() {
        requestClose(false);
    }

    @Override
    public void onQuitClicked() {
        requestClose(true);
    }

    // Jika sesi aktif atau sedang disimpan, penutupan menunggu hasil penyimpanan yang sama.
    private void requestClose(boolean clickedQuit) {
        runOnEdt(() -> {
            if (closeRequested || phase == Phase.CLOSED) {
                return;
            }
            closeRequested = true;
            quitClicked = clickedQuit;
            audio.silence();
            switch (phase) {
                case PLAYING -> finishSession(false);
                case SAVING -> { /* Tunggu penyimpanan yang sudah berjalan. */ }
                default -> closeApplication();
            }
        });
    }

    private void closeApplication() {
        phase = Phase.CLOSED;
        session = null;
        audio.close(quitClicked, () -> runOnEdt(view::closeView));
    }

    /** Meminta sesi aktif diakhiri dan memakai status Model untuk menentukan apakah layar hasil diperlukan. */
    public void endGame() {
        runOnEdt(() -> finishSession(gameWorld.isGameOver()));
    }

    /** Meminta loop berhenti dan menjadwalkan penyimpanan sekali untuk sesi yang masih aktif. */
    private void finishSession(boolean showResults) {
        if (phase != Phase.PLAYING) {
            return;
        }
        phase = Phase.SAVING;  // Hanya transisi ini yang boleh memulai worker simpan.
        Session completed = session;
        completed.loop.stopLoop();
        if (showResults && !closeRequested) {
            audio.playGameOver();
        }
        new Thread(() -> saveSession(completed, showResults), "EcoWarrior-SaveSession").start();
    }

    /** Berjalan di worker simpan agar menunggu loop dan menjalankan SQL tidak memblokir EDT. */
    private void saveSession(Session completed, boolean showResults) {
        // Jangan ambil snapshot akhir atau izinkan reset sebelum worker simulasi berhenti.
        boolean interrupted = false;
        for (;;) {
            try {
                completed.loop.awaitTermination();
                break;
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }

        GameSnapshot result = gameWorld.createSnapshot();
        if (showResults) {
            SwingUtilities.invokeLater(() -> {
                if (phase == Phase.SAVING && session == completed && !closeRequested) {
                    view.showGameOver(result);
                }
            });
        }

        boolean saved = false;
        try {
            achievementModel.accumulateResult(completed.username, result.getDefeatedDestroyers(),
                    result.getExtinguishedFires(), result.getAchievement());
            saved = true;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Gagal menyimpan hasil sesi untuk: " + completed.username, e);
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
            boolean saveOk = saved;
            SwingUtilities.invokeLater(() -> completeSession(completed, showResults, saveOk));
        }
    }

    // Kembali ke EDT untuk memilih layar, mengaktifkan aksi yang diizinkan, atau menyelesaikan penutupan.
    private void completeSession(Session completed, boolean showResults, boolean saved) {
        if (phase != Phase.SAVING || session != completed) {
            return;
        }
        if (closeRequested) {
            if (!saved) {
                view.showErrorMessage("Hasil sesi tidak dapat dikonfirmasi tersimpan. "
                        + "Periksa koneksi database dan data pemain.\n"
                        + "Tutup pesan ini untuk keluar dari aplikasi.");
            }
            closeApplication();
            return;
        }
        if (showResults) {
            completed.saved = saved;
            phase = Phase.RESULTS;
            view.completeGameOverSave(saved);
        } else {
            returnToMenu();
            if (!saved) {
                view.showErrorMessage("Penyimpanan hasil sesi tidak dapat dikonfirmasi. Periksa koneksi database.");
            }
        }
    }

    /** Membuka menu setelah callback pemuatan leaderboard, jika aplikasi belum ditutup. */
    private void returnToMenu() {
        phase = Phase.RETURNING;
        refreshLeaderboard.accept(() -> runOnEdt(() -> {
            if (phase == Phase.RETURNING) {
                session = null;
                phase = Phase.MENU;
                view.showMenu();
                audio.setMusic(Music.MENU);
            }
        }));
    }

    public boolean isSessionActive() {
        return phase == Phase.PLAYING;
    }

    public boolean isSavingInProgress() {
        return phase == Phase.SAVING;
    }

    public boolean isLoopRunning() {
        Session current = session;
        return current != null && current.loop.isRunning();
    }

    public int getTileSizePixels() {
        return tileSizePixels;
    }

    private void runOnEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
