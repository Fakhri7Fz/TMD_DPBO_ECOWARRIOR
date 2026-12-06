package ecowarrior.model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Model yang menangani seluruh akses data pada tabel "tachievement".
 * Dalam arsitektur MVP, hanya class Model ini yang boleh menjalankan query SQL;
 * View tidak pernah mengakses database atau class ini secara langsung.
 */
public class AchievementModel {
    private static final Logger LOGGER = Logger.getLogger(AchievementModel.class.getName());

    private final DatabaseConnection dbConnection;

    public AchievementModel(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    /**
     * Mengambil seluruh data leaderboard dari tabel tachievement,
     * diurutkan berdasarkan nilai achievement tertinggi.
     */
    public List<AchievementRecord> getAllLeaderboard() throws SQLException {
        String sql = "SELECT username, destroyer, fire, achievement "
                   + "FROM tachievement ORDER BY achievement DESC";

        List<AchievementRecord> records = new ArrayList<>();

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                records.add(new AchievementRecord(
                        rs.getString("username"),
                        rs.getInt("destroyer"),
                        rs.getInt("fire"),
                        rs.getInt("achievement")
                ));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Gagal mengambil data leaderboard dari tachievement.", e);
            throw e;
        }

        return records;
    }

    /**
     * Memeriksa apakah username sudah terdaftar di tabel tachievement.
     */
    public boolean isUsernameExists(String username) throws SQLException {
        String sql = "SELECT 1 FROM tachievement WHERE username = ? LIMIT 1";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Gagal memeriksa keberadaan username: " + username, e);
            throw e;
        }
    }

    /**
     * Membuat record pemain baru dengan nilai awal 0 untuk seluruh statistik.
     * Method ini hanya dipanggil oleh Presenter ketika tombol Play diklik.
     */
    public void createPlayer(String username) throws SQLException {
        String sql = "INSERT INTO tachievement (username, destroyer, fire, achievement) "
                   + "VALUES (?, 0, 0, 0)";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Gagal membuat record pemain baru: " + username, e);
            throw e;
        }
    }

    /**
     * Mengakumulasikan hasil sesi ke record pemain yang sudah ada
     * (menjumlahkan nilai lama dengan nilai baru, bukan menimpa).
     * Disediakan pada Tahap 1 sebagai fondasi untuk Tahap Gameplay berikutnya.
     */
    public void accumulateResult(String username, int sessionDestroyer, int sessionFire, int sessionAchievement)
            throws SQLException {
        String sql = "UPDATE tachievement "
                   + "SET destroyer = destroyer + ?, fire = fire + ?, achievement = achievement + ? "
                   + "WHERE username = ?";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, sessionDestroyer);
            stmt.setInt(2, sessionFire);
            stmt.setInt(3, sessionAchievement);
            stmt.setString(4, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Gagal mengakumulasi hasil sesi untuk username: " + username, e);
            throw e;
        }
    }
}
