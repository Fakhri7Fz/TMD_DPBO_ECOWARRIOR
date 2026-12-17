package ecowarrior.presenter;

/**
 * File: GameActions.java — Interface GameActions.
 * Peran: Kontrak input dari View ke GamePresenter.
 *
 * Meneruskan klik petak, Space, aksi layar hasil, dan penutupan jendela.
 * GamePresenter menentukan apakah sebuah aksi dapat dijalankan pada fase sesi saat ini.
 */
public interface GameActions {
    /** Menerima koordinat sel arena dan mengembalikan true jika tembakan berhasil diluncurkan. */
    boolean onArenaCellClicked(int col, int row);

    /** Meminta akhir sesi dan kembali ke menu tanpa membuka layar hasil. */
    void onSpacePressed();

    /** Meminta sesi baru dengan pemain yang sama; Presenter memeriksa status penyimpanan. */
    void onPlayAgainClicked();

    void onMainMenuClicked();

    /** Memberi Presenter kesempatan menyelesaikan sesi sebelum jendela ditutup. */
    void onWindowClosing();
}
