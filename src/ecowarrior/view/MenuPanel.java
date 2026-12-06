package ecowarrior.view;

import ecowarrior.model.AchievementRecord;
import ecowarrior.presenter.MenuPresenter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 * Panel menu awal ECO WARRIOR dengan pendekatan Strict Passive View.
 * Panel ini hanya menampilkan UI (judul, input username, tabel leaderboard, tombol Play/Quit)
 * dan meneruskan aksi pengguna ke MenuPresenter tanpa memproses logika bisnis atau SQL.
 */
public class MenuPanel extends JPanel {
    private static final String[] COLUMN_NAMES = {"Username", "Achievement", "Destroyer", "Fire"};

    private final JTextField usernameField;
    private final JButton playButton;
    private final JButton quitButton;
    private final DefaultTableModel tableModel;

    private MenuPresenter presenter;

    public MenuPanel() {
        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        // Bagian atas: Judul dan input username
        JPanel topPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);

        JLabel titleLabel = new JLabel("ECO WARRIOR", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        topPanel.add(titleLabel, gbc);

        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        topPanel.add(usernameLabel, gbc);

        usernameField = new JTextField(20);
        usernameField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.anchor = GridBagConstraints.WEST;
        topPanel.add(usernameField, gbc);

        add(topPanel, BorderLayout.NORTH);

        // Bagian tengah: Tabel leaderboard dengan scroll
        tableModel = new DefaultTableModel(COLUMN_NAMES, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable leaderboardTable = new JTable(tableModel);
        leaderboardTable.setFillsViewportHeight(true);
        leaderboardTable.setRowHeight(24);
        leaderboardTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(leaderboardTable);
        scrollPane.setPreferredSize(new Dimension(560, 260));
        add(scrollPane, BorderLayout.CENTER);

        // Bagian bawah: Tombol Play dan Quit
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 8));
        playButton = new JButton("Play");
        quitButton = new JButton("Quit");
        playButton.setPreferredSize(new Dimension(110, 34));
        quitButton.setPreferredSize(new Dimension(110, 34));

        buttonPanel.add(playButton);
        buttonPanel.add(quitButton);
        add(buttonPanel, BorderLayout.SOUTH);

        initListeners();
    }

    public void setPresenter(MenuPresenter presenter) {
        this.presenter = presenter;
    }

    /**
     * Memperbarui isi JTable berdasarkan data yang dikirim oleh Presenter.
     * Jika daftar kosong, seluruh baris dihapus dan header tabel tetap tampil.
     */
    public void updateLeaderboard(List<AchievementRecord> records) {
        tableModel.setRowCount(0);
        for (AchievementRecord record : records) {
            tableModel.addRow(new Object[]{
                    record.getUsername(),
                    record.getAchievement(),
                    record.getDestroyer(),
                    record.getFire()
            });
        }
    }

    private void initListeners() {
        playButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.onPlayClicked(usernameField.getText());
            }
        });

        quitButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.onQuitClicked();
            }
        });
    }
}
