package ecowarrior.presenter;

/**
 * File: MenuActions.java — Interface MenuActions.
 * Peran: Kontrak input dari View ke MenuPresenter.
 *
 * Meneruskan Play, Quit, dan aksi kembali dari layar cadangan.
 * Panel meneruskan teks username; validasi dan keputusan navigasi ada di MenuPresenter.
 */
public interface MenuActions {
    /** Meneruskan teks username dari form sebelum divalidasi Presenter. */
    void onPlayClicked(String rawUsername);

    void onQuitClicked();

    void onBackToMenuClicked();
}
