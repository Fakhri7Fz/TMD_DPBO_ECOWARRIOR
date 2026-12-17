package ecowarrior.presenter;

/** Aksi menu awal dan layar placeholder yang diteruskan oleh View. */
public interface MenuActions {
    void onPlayClicked(String rawUsername);

    void onQuitClicked();

    void onBackToMenuClicked();
}
