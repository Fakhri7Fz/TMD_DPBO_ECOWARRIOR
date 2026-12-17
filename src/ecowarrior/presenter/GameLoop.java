package ecowarrior.presenter;

import ecowarrior.model.GameSimulation;
import java.util.Objects;

/**
 * File: GameLoop.java — Kelas GameLoop.
 * Peran: Worker yang dikoordinasikan Presenter untuk memajukan Model.
 *
 * Menjalankan Runnable pada worker dengan sasaran 30 tick per detik. Setiap tick
 * mengukur selang waktu monoton, membatasi deltaTime, memanggil GameSimulation,
 * lalu memberi tahu GamePresenter melalui callback. Loop tidak merender atau menjalankan SQL.
 */
public class GameLoop implements Runnable {
    public static final int TARGET_FPS = 30;
    private static final long TICK_INTERVAL_NANOS = 1_000_000_000L / TARGET_FPS;
    private static final double MAX_DELTA_SECONDS = 0.1;

    private final GameSimulation gameWorld;
    private final Runnable onTickCallback;

    // Flag dapat dibaca worker saat EDT meminta berhenti; join memastikan worker benar-benar selesai.
    private volatile boolean running;
    private Thread loopThread;

    /** Menyimpan simulasi dan callback setelah tick. Callback berjalan pada worker ini, bukan di EDT. */
    public GameLoop(GameSimulation gameWorld, Runnable onTickCallback) {
        this.gameWorld = Objects.requireNonNull(gameWorld, "GameWorld tidak boleh null");
        this.onTickCallback = onTickCallback;
        this.running = false;
    }

    /**
     * Memulai worker thread GameLoop.
     * Pemanggilan berulang saat loop sudah berjalan akan diabaikan agar tidak
     * membuat thread ganda.
     */
    public synchronized void startLoop() {
        if (running || (loopThread != null && loopThread.isAlive())) {
            return;
        }
        running = true;
        loopThread = new Thread(this, "EcoWarrior-GameLoop");
        loopThread.start();
    }

    /**
     * Menghentikan worker thread GameLoop secara aman.
     * Aman dipanggil berulang kali maupun dari thread yang berbeda (misalnya EDT).
     */
    public synchronized void stopLoop() {
        running = false;
        if (loopThread != null) {
            loopThread.interrupt();
        }
    }

    /** Dipanggil worker penyelesaian sesi, bukan EDT, sebelum world boleh di-reset. */
    void awaitTermination() throws InterruptedException {
        Thread worker;
        synchronized (this) {
            worker = loopThread;
        }
        if (worker != null) {
            worker.join();
        }
    }

    /**
     * Memeriksa apakah GameLoop sedang aktif berjalan.
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * Mengukur selang antar-tick dengan waktu monoton, memajukan Model, lalu menunggu sisa waktu tick.
     * Pembatas delta menjaga simulasi agar tidak melonjak setelah thread tertahan.
     */
    @Override
    public void run() {
        long previousTimeNanos = System.nanoTime();

        try {
            while (running && !Thread.currentThread().isInterrupted()) {
                long currentTimeNanos = System.nanoTime();
                double deltaTime = (currentTimeNanos - previousTimeNanos) / 1_000_000_000.0;
                previousTimeNanos = currentTimeNanos;

                // Batasi deltaTime agar jeda OS/sistem tidak menyebabkan lonjakan timer simulasi
                if (deltaTime < 0.0) {
                    deltaTime = 0.0;
                } else if (deltaTime > MAX_DELTA_SECONDS) {
                    deltaTime = MAX_DELTA_SECONDS;
                }

                // Model menerima waktu dalam detik; callback baru berjalan setelah update selesai.
                gameWorld.update(deltaTime);

                if (!running || Thread.currentThread().isInterrupted()) {
                    break;
                }

                if (onTickCallback != null) {
                    onTickCallback.run();
                }

                // Kurangi waktu kerja tick dari interval target agar jeda tidak ditambahkan penuh di setiap tick.
                long elapsedNanos = System.nanoTime() - currentTimeNanos;
                long sleepNanos = TICK_INTERVAL_NANOS - elapsedNanos;
                if (sleepNanos > 0L) {
                    long sleepMillis = sleepNanos / 1_000_000L;
                    int extraNanos = (int) (sleepNanos % 1_000_000L);
                    try {
                        Thread.sleep(sleepMillis, extraNanos);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        } finally {
            running = false;
        }
    }
}
