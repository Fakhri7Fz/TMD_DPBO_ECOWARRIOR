package ecowarrior.view;

import ecowarrior.map.ArenaTheme;
import ecowarrior.map.ThemeAssets;
import ecowarrior.model.AchievementRecord;
import ecowarrior.model.GameSnapshot;
import ecowarrior.presenter.GameActions;
import ecowarrior.presenter.MenuActions;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;

/**
 * File: MainFrame.java — Kelas MainFrame.
 * Peran: View — jendela utama dan implementasi AppViewContract.
 *
 * Mengganti kartu menu, gameplay, dan hasil sesuai AppViewContract; juga menangani
 * layar penuh dan meneruskan penutupan jendela lewat GameActions. Tidak menyimpan skor.
 */
public class MainFrame extends JFrame implements AppViewContract {
    private static final String CARD_MENU = "MENU";
    private static final String CARD_GAMEPLAY_PLACEHOLDER = "GAMEPLAY_PLACEHOLDER";
    private static final String CARD_GAME = "GAME";
    private static final String CARD_GAME_OVER = "GAME_OVER";

    private final CardLayout cardLayout;
    private final JPanel containerPanel;
    private final MenuPanel menuPanel;
    private final GameplayPlaceholderPanel gameplayPlaceholderPanel;
    private final GamePanel gamePanel;
    private final GameOverPanel gameOverPanel;

    private GameActions gamePresenter;
    // Simpan batas jendela normal dan state sebelumnya agar F11 bisa mengembalikannya.
    private boolean fullscreen;
    private Rectangle windowedBounds;
    private int windowedState;

    public MainFrame() {
        this(ThemeAssets.load());
    }

    /**
     * Membuat kartu menu, gameplay, dan hasil yang tetap hidup saat berpindah layar.
     * Permintaan tutup dari sistem diteruskan ke Presenter agar pemeriksaan sesi dan simpan tetap terpusat.
     */
    public MainFrame(ThemeAssets themeAssets) {
        super("ECO WARRIOR - TMD DPBO");

        cardLayout = new CardLayout();
        containerPanel = new JPanel(cardLayout);

        menuPanel = new MenuPanel();
        gameplayPlaceholderPanel = new GameplayPlaceholderPanel();
        gamePanel = new GamePanel(themeAssets);
        gameOverPanel = new GameOverPanel();

        containerPanel.add(menuPanel, CARD_MENU);
        containerPanel.add(gameplayPlaceholderPanel, CARD_GAMEPLAY_PLACEHOLDER);
        containerPanel.add(gamePanel, CARD_GAME);
        containerPanel.add(gameOverPanel, CARD_GAME_OVER);

        setContentPane(containerPanel);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (gamePresenter != null) {
                    gamePresenter.onWindowClosing();
                } else {
                    closeView();
                }
            }
        });

        pack();
        GraphicsConfiguration screen = getGraphicsConfiguration();
        Rectangle usable = screen.getBounds();
        Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        int usableWidth = usable.width - screenInsets.left - screenInsets.right;
        int usableHeight = usable.height - screenInsets.top - screenInsets.bottom;
        int minimumWidth = Math.max(getWidth(), gamePanel.getPreferredSize().width + getInsets().left + getInsets().right);
        int minimumHeight = Math.max(getHeight(), gamePanel.getPreferredSize().height + getInsets().top + getInsets().bottom);
        setMinimumSize(new Dimension(Math.min(minimumWidth, usableWidth), Math.min(minimumHeight, usableHeight)));
        int extraWidth = minimumWidth + ArenaTheme.WIDTH;
        int extraHeight = minimumHeight + ArenaTheme.HEIGHT;
        setSize(extraWidth <= usableWidth && extraHeight <= usableHeight
                ? new Dimension(extraWidth, extraHeight) : getMinimumSize());
        setLocationRelativeTo(null);
        windowedBounds = getBounds();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent event) {
                rememberWindowedBounds();
            }

            @Override
            public void componentResized(ComponentEvent event) {
                rememberWindowedBounds();
            }
        });
        initFullscreenBinding();
    }

    private void rememberWindowedBounds() {
        if (!fullscreen && getExtendedState() == NORMAL) {
            windowedBounds = getBounds();
        }
    }

    // Daftarkan F11 pada root pane agar tidak bergantung pada fokus komponen tertentu.
    private void initFullscreenBinding() {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("released F11"), "toggleFullscreen");
        getRootPane().getActionMap().put("toggleFullscreen", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                toggleFullscreen();
            }
        });
    }

    private void toggleFullscreen() {
        Component focused = getFocusOwner();
        if (!fullscreen) {
            Rectangle monitor = getGraphicsConfiguration().getBounds();
            rememberWindowedBounds();
            windowedState = getExtendedState();
            fullscreen = true;
            // Buat ulang jendela native, bukan kartu atau sesi. dispose() tidak mengirim WINDOW_CLOSING,
            // sehingga tidak memicu penutupan sesi ataupun penyimpanan.
            dispose();
            setExtendedState(NORMAL);
            setUndecorated(true);
            setBounds(monitor);
            setVisible(true);
        } else {
            dispose();
            setUndecorated(false);
            setBounds(windowedBounds);
            setExtendedState(windowedState);
            setVisible(true);
            fullscreen = false;
        }
        if (focused != null) {
            focused.requestFocusInWindow();
        }
    }

    /** Meneruskan aksi dari menu dan placeholder ke Presenter menu. */
    public void setPresenter(MenuActions presenter) {
        menuPanel.setPresenter(presenter);
        gameplayPlaceholderPanel.setPresenter(presenter);
    }

    /** Menautkan aksi gameplay, layar hasil, dan penutupan jendela ke Presenter sesi. */
    public void setGamePresenter(GameActions gamePresenter) {
        this.gamePresenter = gamePresenter;
        gamePanel.setPresenter(gamePresenter);
        gameOverPanel.setPresenter(gamePresenter);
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
    public void showGame() {
        cardLayout.show(containerPanel, CARD_GAME);
        gamePanel.requestFocusInWindow();
    }

    @Override
    public void setActiveUsername(String username) {
        gamePanel.setActiveUsername(username);
    }

    @Override
    public void setArenaTheme(ArenaTheme theme) {
        gamePanel.setArenaTheme(theme);
    }

    @Override
    public void renderGame(GameSnapshot snapshot) {
        gamePanel.renderSnapshot(snapshot);
    }

    /** Menangkap tampilan arena terakhir sebelum beralih ke kartu hasil; View tidak menyimpan skor ke database. */
    @Override
    public void showGameOver(GameSnapshot finalSnapshot) {
        gameOverPanel.showResult(finalSnapshot, gamePanel.captureArena(finalSnapshot));
        cardLayout.show(containerPanel, CARD_GAME_OVER);
    }

    @Override
    public void completeGameOverSave(boolean saved) {
        gameOverPanel.completeSave(saved);
    }

    @Override
    public void showGameOverMenuLoading() {
        gameOverPanel.showMenuLoading();
    }

    @Override
    public void displayLeaderboard(List<AchievementRecord> records) {
        menuPanel.updateLeaderboard(records);
    }

    @Override
    public void showErrorMessage(String message) {
        if (isDisplayable()) {
            JOptionPane.showMessageDialog(this, message, "Informasi", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void closeView() {
        dispose();
    }
}
