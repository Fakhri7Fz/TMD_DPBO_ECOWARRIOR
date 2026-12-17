package ecowarrior.presenter;

import ecowarrior.audio.AudioManager;
import ecowarrior.audio.AudioManager.Effect;
import ecowarrior.model.AchievementStore;
import ecowarrior.model.AchievementRecord;
import ecowarrior.view.AppViewContract;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import javax.swing.SwingUtilities;

/**
 * File: MenuPresenter.java — Kelas MenuPresenter.
 * Peran: Presenter — koordinator menu dan leaderboard.
 *
 * Presenter untuk layar menu awal.
 * Bertanggung jawab menjadi perantara antara View (MenuPanel/MainFrame) dan Model (AchievementStore):
 * memuat leaderboard, memvalidasi username, memastikan username baru hanya dibuat saat Play diklik,
 * lalu menyerahkan awal sesi atau penutupan ke GamePresenter jika sudah terhubung.
 */
public class MenuPresenter implements MenuActions {
    private static final int MAX_USERNAME_LENGTH = 50;

    private final AppViewContract view;
    private final AchievementStore model;
    private final AudioManager audio;
    private GameSessionControl gamePresenter;
    // Dibaca dan diubah di EDT untuk mengabaikan klik Play berulang selama operasi database.
    private boolean preparingPlayer;
    // Nomor permintaan terbaru agar query lama yang selesai belakangan tidak menimpa tabel.
    private int leaderboardRequest;

    public MenuPresenter(AppViewContract view, AchievementStore model, AudioManager audio) {
        this.view = view;
        this.model = model;
        this.audio = audio;
    }

    /** Menautkan Presenter sesi. Tanpa tautan ini, aksi Play menampilkan placeholder lama. */
    public void setGamePresenter(GameSessionControl gamePresenter) {
        this.gamePresenter = gamePresenter;
    }

    /**
     * Meminta seluruh data leaderboard dari Model lalu mengirimkannya ke View.
     * Jika database gagal diakses, View tetap menampilkan header tabel kosong
     * beserta pesan error yang mudah dipahami pengguna.
     */
    public void loadLeaderboard() {
        loadLeaderboard(() -> {});
    }

    /**
     * Memulai pembacaan leaderboard dari EDT, tetapi menjalankan query di worker.
     *
     * @param onLoaded callback EDT setelah tabel diperbarui untuk permintaan terbaru
     */
    public void loadLeaderboard(Runnable onLoaded) {
        int request = ++leaderboardRequest;
        new Thread(() -> {
            try {
                List<AchievementRecord> records = model.getAllLeaderboard();
                SwingUtilities.invokeLater(() -> finishLeaderboardLoad(request, records, onLoaded, null));
            } catch (SQLException e) {
                String error = buildDatabaseErrorMessage("Gagal memuat leaderboard dari database.", e);
                SwingUtilities.invokeLater(() -> finishLeaderboardLoad(request, Collections.emptyList(), onLoaded, error));
            }
        }, "EcoWarrior-Leaderboard").start();
    }

    private void finishLeaderboardLoad(int request, List<AchievementRecord> records, Runnable onLoaded, String error) {
        if (request != leaderboardRequest) {
            return;
        }
        view.displayLeaderboard(records);
        onLoaded.run();
        if (error != null) {
            view.showErrorMessage(error);
        }
    }

    /**
     * Dipanggil oleh View ketika tombol Play diklik.
     * Validasi dan keputusan simpan username sepenuhnya berada di Presenter, bukan di View.
     */
    @Override
    public void onPlayClicked(String rawUsername) {
        if (preparingPlayer) {
            return;
        }
        String username = (rawUsername == null) ? "" : rawUsername.trim();

        if (username.isEmpty()) {
            view.showErrorMessage("Username tidak boleh kosong.");
            return;
        }

        if (username.length() > MAX_USERNAME_LENGTH) {
            view.showErrorMessage("Username maksimal " + MAX_USERNAME_LENGTH + " karakter.");
            return;
        }

        // Record baru dibuat di worker hanya setelah username lolos validasi dan Play ditekan.
        preparingPlayer = true;
        audio.play(Effect.BUTTON);
        new Thread(() -> {
            try {
                if (!model.isUsernameExists(username)) {
                    model.createPlayer(username);
                }
                SwingUtilities.invokeLater(() -> {
                    preparingPlayer = false;
                    if (gamePresenter != null) {
                        gamePresenter.startGame(username);
                    } else {
                        view.showGameplayPlaceholder(username);
                    }
                });
            } catch (SQLException e) {
                String error = buildDatabaseErrorMessage("Gagal memproses data pemain ke database.", e);
                SwingUtilities.invokeLater(() -> {
                    preparingPlayer = false;
                    view.showErrorMessage(error);
                });
            }
        }, "EcoWarrior-PreparePlayer").start();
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
    @Override
    public void onBackToMenuClicked() {
        audio.play(Effect.BUTTON);
        loadLeaderboard(view::showMenu);
    }

    /**
     * Dipanggil saat tombol Quit diklik.
     */
    @Override
    public void onQuitClicked() {
        if (gamePresenter != null) {
            gamePresenter.onQuitClicked();
        } else {
            audio.close(true, () -> SwingUtilities.invokeLater(view::closeView));
        }
    }
}
