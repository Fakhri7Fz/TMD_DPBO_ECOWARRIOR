package ecowarrior;

import ecowarrior.audio.AudioManager;
import ecowarrior.map.ThemeAssets;
import ecowarrior.model.AchievementModel;
import ecowarrior.model.DatabaseConnection;
import ecowarrior.model.GameWorld;
import ecowarrior.presenter.GamePresenter;
import ecowarrior.presenter.MenuPresenter;
import ecowarrior.view.MainFrame;
import java.util.random.RandomGenerator;
import javax.swing.SwingUtilities;

/*
 * Saya Fakhri Fauzan dengan NIM 2501536 sebagai manusia yang berTuhan, saya mengerjakan 
 * evaluasi Tugas Masa Depan dalam mata kuliah Desain dan Pemrograman Berorientasi Objek 
 * untuk keberkahanNya maka saya tidak melakukan kecurangan seperti yang telah dispesifikasikan. 
 * Aamiin.
 */

/**
 * File: Main.java — Kelas Main.
 * Peran: Titik perakitan (composition root), di luar tiga lapisan MVP.
 *
 * Kelas Main sebagai titik masuk utama aplikasi ECO WARRIOR.
 * Bertugas merakit seluruh komponen MVP (Model, View, Presenter) dan memastikan
 * seluruh GUI Swing
 * dijalankan pada Event Dispatch Thread (EDT) melalui
 * SwingUtilities.invokeLater().
 */
public class Main {
    /**
     * Memuat paket tema sebelum masuk ke EDT, lalu merakit Model, View, Presenter,
     * dan audio.
     * Menu ditampilkan dengan segera; Presenter memuat leaderboard tanpa menahan
     * EDT.
     */
    public static void main(String[] args) {
        ThemeAssets themeAssets = ThemeAssets.load();
        SwingUtilities.invokeLater(() -> {
            DatabaseConnection dbConnection = new DatabaseConnection();
            AchievementModel achievementModel = new AchievementModel(dbConnection);
            GameWorld gameWorld = new GameWorld();
            AudioManager audio = new AudioManager();

            MainFrame mainFrame = new MainFrame(themeAssets);
            MenuPresenter menuPresenter = new MenuPresenter(mainFrame, achievementModel, audio);
            GamePresenter gamePresenter = new GamePresenter(
                    mainFrame,
                    gameWorld,
                    achievementModel,
                    menuPresenter::loadLeaderboard,
                    audio,
                    GamePresenter.DEFAULT_TILE_SIZE_PIXELS,
                    RandomGenerator.getDefault(),
                    themeAssets::rulesFor);

            // Tautkan aksi dari kedua layar setelah semua objek MVP selesai dibuat.
            menuPresenter.setGamePresenter(gamePresenter);
            mainFrame.setPresenter(menuPresenter);
            mainFrame.setGamePresenter(gamePresenter);

            mainFrame.showView();
            audio.setMusic(AudioManager.Music.MENU);
            menuPresenter.loadLeaderboard();
        });
    }
}
