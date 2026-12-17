package ecowarrior.model;

import java.sql.SQLException;
import java.util.List;

/** Operasi leaderboard dan penyimpanan hasil pemain yang diperlukan Presenter. */
public interface AchievementStore {
    List<AchievementRecord> getAllLeaderboard() throws SQLException;

    boolean isUsernameExists(String username) throws SQLException;

    void createPlayer(String username) throws SQLException;

    /** Menambahkan hasil satu sesi ke total pemain yang sudah terdaftar. */
    void accumulateResult(String username, int sessionDestroyer, int sessionFire, int sessionAchievement)
            throws SQLException;
}
