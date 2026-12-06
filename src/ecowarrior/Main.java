package ecowarrior;

import ecowarrior.model.AchievementModel;
import ecowarrior.model.DatabaseConnection;
import ecowarrior.presenter.MenuPresenter;
import ecowarrior.view.MainFrame;
import javax.swing.SwingUtilities;

/*
 * Saya Fakhri Fauzan sebagai manusia yang berTuhan, saya mengerjakan evaluasi Tugas Masa Depan
 * dalam mata kuliah Desain dan Pemrograman Berorientasi Objek untuk keberkahanNya maka
 * saya tidak melakukan kecurangan seperti yang telah dispesifikasikan. Aamiin.
 */

/**
 * Kelas Main sebagai titik masuk utama aplikasi ECO WARRIOR.
 * Bertugas merakit komponen MVP (Model, View, Presenter) dan memastikan seluruh
 * GUI Swing
 * dijalankan pada Event Dispatch Thread (EDT) melalui
 * SwingUtilities.invokeLater().
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            DatabaseConnection dbConnection = new DatabaseConnection();
            AchievementModel achievementModel = new AchievementModel(dbConnection);

            MainFrame mainFrame = new MainFrame();
            MenuPresenter menuPresenter = new MenuPresenter(mainFrame, achievementModel);

            mainFrame.setPresenter(menuPresenter);
            mainFrame.showView();
            menuPresenter.loadLeaderboard();
        });
    }
}
