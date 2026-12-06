package ecowarrior.view;

import ecowarrior.model.AchievementRecord;
import java.util.List;

/**
 * Kontrak komunikasi dari Presenter ke View.
 * Dengan interface ini, Presenter tidak perlu bergantung pada detail komponen Swing tertentu,
 * dan View tetap pasif (hanya menjalankan perintah tampilan dari Presenter).
 */
public interface AppViewContract {
    void showMenu();

    void showGameplayPlaceholder(String username);

    void displayLeaderboard(List<AchievementRecord> records);

    void showErrorMessage(String message);

    void closeView();
}
