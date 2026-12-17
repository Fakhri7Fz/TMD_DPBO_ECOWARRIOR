package ecowarrior.view;

import ecowarrior.map.ArenaTheme;
import ecowarrior.model.AchievementRecord;
import ecowarrior.model.GameSnapshot;
import java.util.List;

/**
 * File: AppViewContract.java — Interface AppViewContract.
 * Peran: Kontrak output yang dipakai Presenter untuk mengarahkan View.
 *
 * Kontrak komunikasi dari Presenter ke View.
 * Dengan interface ini, Presenter tidak perlu bergantung pada detail komponen Swing tertentu,
 * dan View tetap pasif (hanya menjalankan perintah tampilan dari Presenter).
 */
public interface AppViewContract {
    void showMenu();

    /** Menampilkan placeholder lama jika MenuPresenter belum terhubung ke Presenter sesi. */
    void showGameplayPlaceholder(String username);

    void showGame();

    void setActiveUsername(String username);

    /** Menerima tema visual untuk sesi baru. Implementasi View boleh mengabaikannya. */
    default void setArenaTheme(ArenaTheme theme) {}

    /** Menampilkan kondisi sesi dari snapshot, tanpa membaca simulasi secara langsung. */
    void renderGame(GameSnapshot snapshot);

    /** Menampilkan statistik akhir sesi. Penyimpanan hasil masih dikelola Presenter. */
    void showGameOver(GameSnapshot finalSnapshot);

    /** Menerima status penyimpanan untuk memperbarui pesan dan tombol pada layar hasil. */
    void completeGameOverSave(boolean saved);

    void showGameOverMenuLoading();

    /** Menampilkan daftar hasil dari Presenter. View tidak mengambil data langsung dari database. */
    void displayLeaderboard(List<AchievementRecord> records);

    void showErrorMessage(String message);

    void closeView();
}
