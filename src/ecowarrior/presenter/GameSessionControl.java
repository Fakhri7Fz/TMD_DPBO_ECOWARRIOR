package ecowarrior.presenter;

/** Operasi sesi yang diperlukan Presenter menu setelah menerima aksi pengguna. */
public interface GameSessionControl {
    void startGame(String rawUsername);

    void onQuitClicked();
}
