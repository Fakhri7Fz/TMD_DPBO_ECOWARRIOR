package ecowarrior.presenter;

import ecowarrior.model.AchievementModel;
import ecowarrior.model.AchievementRecord;
import ecowarrior.view.AppViewContract;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/**
 * Presenter untuk layar menu awal.
 * Bertanggung jawab menjadi perantara antara View (MenuPanel/MainFrame) dan Model (AchievementModel):
 * memuat leaderboard, memvalidasi username, memastikan username baru hanya dibuat saat Play diklik,
 * serta mengarahkan transisi ke layar gameplay placeholder atau keluar aplikasi.
 */
public class MenuPresenter {
    private static final int MAX_USERNAME_LENGTH = 50;

    private final AppViewContract view;
    private final AchievementModel model;

    public MenuPresenter(AppViewContract view, AchievementModel model) {
        this.view = view;
        this.model = model;
    }

    /**
     * Meminta seluruh data leaderboard dari Model lalu mengirimkannya ke View.
     * Jika database gagal diakses, View tetap menampilkan header tabel kosong
     * beserta pesan error yang mudah dipahami pengguna.
     */
    public void loadLeaderboard() {
        try {
            List<AchievementRecord> records = model.getAllLeaderboard();
            view.displayLeaderboard(records);
        } catch (SQLException e) {
            view.displayLeaderboard(Collections.emptyList());
            view.showErrorMessage(buildDatabaseErrorMessage(
                    "Gagal memuat leaderboard dari database.", e));
        }
    }

    /**
     * Dipanggil oleh View ketika tombol Play diklik.
     * Validasi dan keputusan simpan username sepenuhnya berada di Presenter, bukan di View.
     */
    public void onPlayClicked(String rawUsername) {
        String username = (rawUsername == null) ? "" : rawUsername.trim();

        if (username.isEmpty()) {
            view.showErrorMessage("Username tidak boleh kosong.");
            return;
        }

        if (username.length() > MAX_USERNAME_LENGTH) {
            view.showErrorMessage("Username maksimal " + MAX_USERNAME_LENGTH + " karakter.");
            return;
        }

        try {
            if (!model.isUsernameExists(username)) {
                model.createPlayer(username);
            }
            view.showGameplayPlaceholder(username);
        } catch (SQLException e) {
            view.showErrorMessage(buildDatabaseErrorMessage(
                    "Gagal memproses data pemain ke database.", e));
        }
    }

    private String buildDatabaseErrorMessage(String prefix, SQLException e) {
        String detail = (e.getMessage() != null && e.getMessage().contains("Driver database"))
                ? "Driver JDBC (lib/mysql-connector-j.jar) belum termuat di classpath."
                : "Pastikan layanan MySQL/MariaDB aktif dan database 'dbecowarrior' sudah dibuat.";
        return prefix + "\n" + detail;
    }

    /**
     * Dipanggil saat pengguna kembali dari placeholder gameplay ke menu awal.
     * Leaderboard dimuat ulang agar record baru yang dibuat saat Play langsung terlihat.
     */
    public void onBackToMenuClicked() {
        loadLeaderboard();
        view.showMenu();
    }

    /**
     * Dipanggil saat tombol Quit diklik.
     */
    public void onQuitClicked() {
        view.closeView();
    }
}
