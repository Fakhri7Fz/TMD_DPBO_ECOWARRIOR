package ecowarrior.presenter;

/**
 * File: GameSessionControl.java — Interface GameSessionControl.
 * Peran: Kontrak antara MenuPresenter dan GamePresenter.
 *
 * Membatasi akses MenuPresenter ke operasi mulai sesi dan keluar aplikasi.
 * Aksi khusus gameplay seperti menembak atau Play Again tidak diperlukan oleh menu.
 */
public interface GameSessionControl {
    /** Memulai sesi dari menu setelah MenuPresenter menyiapkan data pemain. */
    void startGame(String rawUsername);

    void onQuitClicked();
}
