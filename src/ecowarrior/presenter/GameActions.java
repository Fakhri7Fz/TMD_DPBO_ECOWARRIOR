package ecowarrior.presenter;

/** Aksi dari arena, layar hasil, dan jendela utama. */
public interface GameActions {
    /** Menerima koordinat sel arena dan mengembalikan true jika tembakan berhasil diluncurkan. */
    boolean onArenaCellClicked(int col, int row);

    void onSpacePressed();

    void onPlayAgainClicked();

    void onMainMenuClicked();

    void onWindowClosing();
}
