package ecowarrior.view;

import ecowarrior.presenter.MenuActions;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * File: GameplayPlaceholderPanel.java — Kelas GameplayPlaceholderPanel.
 * Peran: View — layar cadangan.
 *
 * Menampilkan nama pemain jika MenuPresenter belum terhubung ke pengendali sesi.
 * Panel tidak menjalankan simulasi dan meneruskan tombol kembali melalui MenuActions.
 */
public class GameplayPlaceholderPanel extends JPanel {
    private final JLabel playerLabel;
    private MenuActions presenter;

    /** Menyiapkan layar cadangan untuk alur tanpa GamePresenter; panel ini tidak menjalankan simulasi. */
    public GameplayPlaceholderPanel() {
        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));

        JLabel titleLabel = new JLabel("ECO WARRIOR - GAMEPLAY COMING SOON", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        add(titleLabel, BorderLayout.CENTER);

        playerLabel = new JLabel("Pemain aktif: -", SwingConstants.CENTER);
        playerLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        add(playerLabel, BorderLayout.NORTH);

        JButton backButton = new JButton("Kembali ke Menu");
        backButton.setPreferredSize(new Dimension(160, 34));
        backButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.onBackToMenuClicked();
            }
        });

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bottomPanel.add(backButton);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public void setPresenter(MenuActions presenter) {
        this.presenter = presenter;
    }

    /** Menampilkan nama dari Presenter tanpa memeriksa atau menulis database. */
    public void setActiveUsername(String username) {
        playerLabel.setText("Pemain aktif: " + username);
    }
}
