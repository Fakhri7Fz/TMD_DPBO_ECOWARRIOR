package ecowarrior.view;

import ecowarrior.model.AchievementRecord;
import ecowarrior.presenter.MenuActions;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * File: MenuPanel.java — Kelas MenuPanel.
 * Peran: View — menu awal dan leaderboard.
 *
 * Menampilkan form username, tombol menu, dan data leaderboard yang diberikan
 * Presenter. MenuActions menyalurkan input tanpa membuka akses ke Model.
 */
public class MenuPanel extends JPanel {
    private static final Logger LOGGER = Logger.getLogger(MenuPanel.class.getName());
    private static final String BACKGROUND_PATH = "eco_warrior_assets/assets/backgrounds/main_menu_bg.png";
    private static final String[] COLUMN_NAMES = {"Username", "Achievement", "Destroyer", "Fire"};

    private static final Color INK = new Color(15, 31, 23);
    private static final Color PANEL = new Color(23, 43, 31);
    private static final Color ROW_ALTERNATE = new Color(29, 52, 37);
    private static final Color TABLE_HEADER = new Color(48, 74, 49);
    private static final Color STROKE = new Color(88, 123, 75);
    private static final Color MUTED = new Color(181, 204, 164);
    private static final Color PAPER = new Color(237, 245, 215);
    private static final Color LIME = new Color(200, 247, 122);
    private static final Font UI_FONT = new Font(Font.MONOSPACED, Font.PLAIN, 13);
    private static final Border CELL_PADDING = BorderFactory.createEmptyBorder(0, 8, 0, 8);

    // Gambar latar dimuat saat panel dibuat, bukan setiap repaint.
    private final BufferedImage background = loadBackground();
    private final JTextField usernameField;
    private final JButton playButton;
    private final JButton quitButton;
    private final DefaultTableModel tableModel;

    private MenuActions presenter;

    /** Menyiapkan form username dan tabel leaderboard hanya-baca. Data dan validasi berasal dari Presenter. */
    public MenuPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(INK);
        setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        usernameField = new JTextField(20);
        playButton = new MenuButton("PLAY", true);
        quitButton = new MenuButton("QUIT", false);
        tableModel = new DefaultTableModel(COLUMN_NAMES, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JPanel stack = new JPanel(new BorderLayout(0, 12));
        stack.setOpaque(false);
        stack.setAlignmentX(CENTER_ALIGNMENT);
        stack.setMaximumSize(new Dimension(462, 370));
        stack.add(createHeader(), BorderLayout.NORTH);
        stack.add(createLeaderboard(), BorderLayout.CENTER);

        add(Box.createVerticalGlue());
        add(stack);
        add(Box.createVerticalGlue());
        initListeners();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);
        header.add(new PixelTitle(), BorderLayout.NORTH);

        JPanel form = new JPanel(new BorderLayout(0, 5));
        form.setBackground(PANEL);
        form.setBorder(panelBorder());
        JLabel username = new JLabel("USERNAME");
        username.setFont(UI_FONT.deriveFont(Font.BOLD, 11f));
        username.setForeground(MUTED);
        username.setLabelFor(usernameField);
        form.add(username, BorderLayout.NORTH);

        usernameField.setFont(UI_FONT);
        usernameField.setForeground(PAPER);
        usernameField.setBackground(INK);
        usernameField.setCaretColor(LIME);
        usernameField.setSelectionColor(new Color(69, 103, 56));
        usernameField.setSelectedTextColor(PAPER);
        usernameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(STROKE),
                BorderFactory.createEmptyBorder(4, 9, 4, 9)));
        usernameField.setMinimumSize(new Dimension(74, 36));

        JPanel actions = new JPanel(new BorderLayout(7, 0));
        actions.setOpaque(false);
        actions.add(playButton, BorderLayout.CENTER);
        actions.add(quitButton, BorderLayout.EAST);

        JPanel controls = new JPanel(new BorderLayout(9, 0));
        controls.setOpaque(false);
        controls.add(usernameField, BorderLayout.CENTER);
        controls.add(actions, BorderLayout.EAST);
        form.add(controls, BorderLayout.CENTER);
        header.add(form, BorderLayout.CENTER);
        return header;
    }

    // Gunakan scroll pane agar semua baris bisa diakses tanpa memperbesar jendela.
    private JPanel createLeaderboard() {
        JPanel panel = new JPanel(new BorderLayout(0, 7));
        panel.setBackground(PANEL);
        panel.setBorder(panelBorder());

        JLabel title = new JLabel("LEADERBOARD");
        title.setFont(UI_FONT.deriveFont(Font.BOLD, 16f));
        title.setForeground(LIME);
        panel.add(title, BorderLayout.NORTH);

        JTable table = new JTable(tableModel);
        table.setFont(UI_FONT);
        table.setForeground(PAPER);
        table.setBackground(INK);
        table.setSelectionBackground(new Color(65, 97, 51));
        table.setSelectionForeground(PAPER);
        table.setFillsViewportHeight(true);
        table.setRowHeight(25);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));

        DefaultTableCellRenderer cells = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value,
                    boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
                setBorder(CELL_PADDING);
                setBackground(selected ? source.getSelectionBackground() : row % 2 == 0 ? INK : ROW_ALTERNATE);
                setForeground(selected ? source.getSelectionForeground() : column == 1 ? LIME : PAPER);
                setToolTipText(column == 0 && value != null ? "Username: " + value : null);
                return this;
            }
        };
        cells.putClientProperty("html.disable", true);
        table.setDefaultRenderer(Object.class, cells);

        JTableHeader tableHeader = table.getTableHeader();
        tableHeader.setReorderingAllowed(false);
        tableHeader.setPreferredSize(new Dimension(0, 25));
        tableHeader.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value,
                    boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setFont(UI_FONT.deriveFont(Font.BOLD, 12f));
                setForeground(PAPER);
                setBackground(TABLE_HEADER);
                setBorder(CELL_PADDING);
                setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
                return this;
            }
        });

        int[] widths = {150, 99, 81, 54};
        int[] minimums = {64, 94, 77, 53};
        for (int i = 0; i < widths.length; i++) {
            var column = table.getColumnModel().getColumn(i);
            column.setPreferredWidth(widths[i]);
            column.setMinWidth(minimums[i]);
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setColumnHeaderView(tableHeader);
        scroll.setPreferredSize(new Dimension(385, 160));
        scroll.setMinimumSize(new Dimension(300, 80));
        scroll.setBorder(BorderFactory.createLineBorder(STROKE));
        scroll.getViewport().setBackground(INK);
        JPanel scrollCorner = new JPanel();
        scrollCorner.setBackground(TABLE_HEADER);
        scroll.setCorner(JScrollPane.UPPER_RIGHT_CORNER, scrollCorner);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(13, 0));
        scroll.getVerticalScrollBar().setUnitIncrement(table.getRowHeight());
        scroll.getVerticalScrollBar().setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                thumbColor = STROKE;
                trackColor = INK;
                thumbDarkShadowColor = INK;
                thumbLightShadowColor = STROKE;
                thumbHighlightColor = STROKE;
            }

            @Override
            protected JButton createDecreaseButton(int direction) {
                return new BasicArrowButton(direction, TABLE_HEADER, INK, MUTED, STROKE);
            }

            @Override
            protected JButton createIncreaseButton(int direction) {
                return new BasicArrowButton(direction, TABLE_HEADER, INK, MUTED, STROKE);
            }
        });
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private static Border panelBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 4, 0, INK),
                        BorderFactory.createLineBorder(STROKE, 2)),
                BorderFactory.createEmptyBorder(8, 10, 9, 10));
    }

    private static BufferedImage loadBackground() {
        try {
            BufferedImage image = ImageIO.read(new File(BACKGROUND_PATH));
            if (image == null) {
                LOGGER.log(Level.WARNING, "Format background menu tidak didukung: " + BACKGROUND_PATH);
            }
            return image;
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Background menu tidak dapat dimuat: " + BACKGROUND_PATH);
            return null;
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (background == null) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            double scale = Math.max((double) getWidth() / background.getWidth(),
                    (double) getHeight() / background.getHeight());
            int width = (int) Math.ceil(background.getWidth() * scale);
            int height = (int) Math.ceil(background.getHeight() * scale);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(background, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
            g.setColor(new Color(13, 33, 22, 35));
            g.fillRect(0, 0, getWidth(), getHeight());
        } finally {
            g.dispose();
        }
    }

    public void setPresenter(MenuActions presenter) {
        this.presenter = presenter;
    }

    /** Memperbarui tabel dari DTO yang dikirim Presenter, tanpa mengubah urutan data. */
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

    // Teruskan username mentah dan aksi tombol; jangan menyiapkan pemain di View.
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

    private static final class PixelTitle extends JLabel {
        // Bitmap 5×7 untuk judul; teks LABEL tetap tersedia untuk pembaca layar.
        private static final int[][] GLYPHS = {
            {31, 16, 16, 30, 16, 16, 31}, {15, 16, 16, 16, 16, 16, 15},
            {14, 17, 17, 17, 17, 17, 14}, {0, 0, 0, 0, 0, 0, 0},
            {17, 17, 17, 21, 21, 21, 10}, {14, 17, 17, 31, 17, 17, 17},
            {30, 17, 17, 30, 20, 18, 17}, {30, 17, 17, 30, 20, 18, 17},
            {31, 4, 4, 4, 4, 4, 31}, {14, 17, 17, 17, 17, 17, 14},
            {30, 17, 17, 30, 20, 18, 17}
        };
        private static final int TITLE_UNITS = GLYPHS.length * 6 - 1;

        PixelTitle() {
            super("ECO WARRIOR", SwingConstants.CENTER);
            setPreferredSize(new Dimension(400, 56));
            setMinimumSize(new Dimension(220, 56));
        }

        @Override
        protected void paintComponent(Graphics g) {
            int pixel = Math.max(1, Math.min(6, (getWidth() - 12) / TITLE_UNITS));
            int x = (getWidth() - TITLE_UNITS * pixel) / 2;
            int y = (getHeight() - 7 * pixel) / 2 - 2;
            g.setColor(INK);
            drawGlyphs(g, x, y, pixel, 2);
            drawGlyphs(g, x + 3, y + 4, pixel, 1);
            g.setColor(PAPER);
            drawGlyphs(g, x, y, pixel, 0);
        }

        private void drawGlyphs(Graphics g, int x, int y, int pixel, int outline) {
            for (int letter = 0; letter < GLYPHS.length; letter++) {
                for (int row = 0; row < 7; row++) {
                    for (int col = 0; col < 5; col++) {
                        if ((GLYPHS[letter][row] & (16 >> col)) != 0) {
                            g.fillRect(x + (letter * 6 + col) * pixel - outline, y + row * pixel - outline,
                                    pixel + 2 * outline, pixel + 2 * outline);
                        }
                    }
                }
            }
        }
    }

    private static final class MenuButton extends JButton {
        private final boolean primary;

        MenuButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setFont(UI_FONT.deriveFont(Font.BOLD, primary ? 17f : 13f));
            setPreferredSize(new Dimension(primary ? 114 : 62, 42));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            boolean pressed = getModel().isPressed() && getModel().isArmed();
            int y = pressed ? 4 : 0;
            int height = getHeight() - 4;
            Color face = primary ? LIME : new Color(48, 72, 48);
            if (getModel().isRollover()) {
                face = face.brighter();
            }

            g.setColor(INK);
            g.fillRect(0, 4, getWidth(), height);
            g.setColor(face);
            g.fillRect(0, y, getWidth(), height);
            g.setColor(STROKE);
            g.drawRect(0, y, getWidth() - 1, height - 1);
            if (hasFocus()) {
                g.setColor(primary ? INK : PAPER);
                g.drawRect(3, y + 3, getWidth() - 7, height - 7);
            }

            g.setFont(getFont());
            g.setColor(primary ? INK : PAPER);
            FontMetrics fm = g.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(getText())) / 2;
            int baseline = y + (height - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString(getText(), x, baseline);
        }
    }
}
