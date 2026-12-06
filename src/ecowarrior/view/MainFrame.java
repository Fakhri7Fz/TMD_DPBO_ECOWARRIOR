package ecowarrior.view;

import ecowarrior.model.AchievementRecord;
import ecowarrior.presenter.MenuPresenter;
import java.awt.CardLayout;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

/**
 * JFrame utama aplikasi ECO WARRIOR yang mengimplementasikan AppViewContract.
 * Bertugas mengelola perpindahan panel (Menu Awal dan Gameplay Placeholder) menggunakan CardLayout
 * serta menampilkan pesan error kepada pengguna sesuai perintah Presenter.
 */
public class MainFrame extends JFrame implements AppViewContract {
    private static final String CARD_MENU = "MENU";
    private static final String CARD_GAMEPLAY_PLACEHOLDER = "GAMEPLAY_PLACEHOLDER";

    private final CardLayout cardLayout;
    private final JPanel containerPanel;
    private final MenuPanel menuPanel;
    private final GameplayPlaceholderPanel gameplayPlaceholderPanel;

    public MainFrame() {
        super("ECO WARRIOR - TMD DPBO");

        cardLayout = new CardLayout();
        containerPanel = new JPanel(cardLayout);

        menuPanel = new MenuPanel();
        gameplayPlaceholderPanel = new GameplayPlaceholderPanel();

        containerPanel.add(menuPanel, CARD_MENU);
        containerPanel.add(gameplayPlaceholderPanel, CARD_GAMEPLAY_PLACEHOLDER);

        setContentPane(containerPanel);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    public void setPresenter(MenuPresenter presenter) {
        menuPanel.setPresenter(presenter);
        gameplayPlaceholderPanel.setPresenter(presenter);
    }

    public void showView() {
        setVisible(true);
    }

    @Override
    public void showMenu() {
        cardLayout.show(containerPanel, CARD_MENU);
    }

    @Override
    public void showGameplayPlaceholder(String username) {
        gameplayPlaceholderPanel.setActiveUsername(username);
        cardLayout.show(containerPanel, CARD_GAMEPLAY_PLACEHOLDER);
    }

    @Override
    public void displayLeaderboard(List<AchievementRecord> records) {
        menuPanel.updateLeaderboard(records);
    }

    @Override
    public void showErrorMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Informasi", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void closeView() {
        dispose();
        System.exit(0);
    }
}
