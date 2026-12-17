package ecowarrior.model;

import java.sql.SQLException;
import java.util.List;

/**
 * File: AchievementStore.java — Interface AchievementStore.
 * Peran: Kontrak Model — operasi penyimpanan yang dipakai Presenter.
 *
 * Mendefinisikan pembacaan leaderboard, pemeriksaan dan pembuatan pemain, serta
 * akumulasi hasil. Presenter menggunakan kontrak ini tanpa mengetahui query JDBC.
 */
public interface AchievementStore {
    /** Mengambil total pemain untuk ditampilkan sebagai leaderboard. */
    List<AchievementRecord> getAllLeaderboard() throws SQLException;

    /** Memeriksa apakah username sudah terdaftar tanpa menulis data baru. */
    boolean isUsernameExists(String username) throws SQLException;

    /** Menyimpan pemain baru dengan nilai awal nol. */
    void createPlayer(String username) throws SQLException;

    /** Menambahkan hasil satu sesi ke total pemain yang sudah terdaftar. */
    void accumulateResult(String username, int sessionDestroyer, int sessionFire, int sessionAchievement)
            throws SQLException;
}
