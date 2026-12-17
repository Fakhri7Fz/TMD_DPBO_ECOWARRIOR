package ecowarrior.model;

import java.util.Set;

/**
 * File: GameSimulation.java — Interface GameSimulation.
 * Peran: Kontrak Model — simulasi untuk Presenter dan GameLoop.
 *
 * Menyediakan reset arena dengan ArenaRules, pembaruan tick, dan perintah tembakan.
 * Presenter membaca snapshot, status akhir, dan event tanpa mengakses koleksi entitas.
 */
public interface GameSimulation {
    /** Menginisialisasi sesi baru dengan aturan layout tema yang dipilih Presenter. */
    void resetWorld(ArenaRules rules);

    /** Memajukan simulasi sebesar deltaTime dalam detik. */
    void update(double deltaTime);

    /** Menyalin kondisi sesi untuk render atau pencatatan hasil, tanpa mengekspos entitas internal. */
    GameSnapshot createSnapshot();

    /** Menerima petak bidik dan mengembalikan true hanya jika proyektil diluncurkan. */
    boolean commandAttackAt(int col, int row);

    boolean isGameOver();

    /** Mengambil dan mengosongkan kejadian simulasi yang tertunda. */
    Set<GameEvent> drainEvents();

    int getActiveFireCount();
}
