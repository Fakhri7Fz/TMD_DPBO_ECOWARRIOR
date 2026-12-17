package ecowarrior.view;

import ecowarrior.model.GameSnapshot;
import ecowarrior.presenter.GameActions;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * File: GameOverPanel.java — Kelas GameOverPanel.
 * Peran: View — layar hasil sesi.
 *
 * Menampilkan snapshot hasil sesi dan latar arena terakhir. Tombol mengikuti
 * status simpan dari Presenter, lalu meneruskan aksi melalui GameActions.
 */
final class GameOverPanel extends JPanel {
    private static final Color LIME = new Color(196, 243, 121);
    private static final Color INK = new Color(17, 35, 27);
    private static final Color COPY = new Color(231, 240, 219);
    private static final Color MUTED = new Color(174, 198, 169);
    private static final Color STROKE = new Color(92, 125, 84);

    private final JLabel reason = label("", 14, Font.PLAIN, COPY);
    private final JLabel achievement = label("0", 36, Font.BOLD, LIME);
    private final JLabel destroyers = label("0", 36, Font.BOLD, new Color(255, 190, 128));
    private final JLabel fires = label("0", 36, Font.BOLD, new Color(140, 222, 223));
    private final JLabel saveStatus = label(" ", 12, Font.PLAIN, MUTED);
    private final JButton playAgain = new PixelButton("PLAY AGAIN", true);
    private final JButton mainMenu = new PixelButton("MAIN MENU", false);
    private GameActions presenter;
    // Gambar arena terakhir untuk latar statis; panel hasil tidak menjalankan GameLoop.
    private BufferedImage arena;

    GameOverPanel() {
        setLayout(new GridBagLayout());
        setBackground(INK);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(new Color(23, 42, 32));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(STROKE, 2),
                BorderFactory.createEmptyBorder(24, 24, 18, 24)));

        PixelTitle title = new PixelTitle();
        title.setAlignmentX(CENTER_ALIGNMENT);
        reason.setAlignmentX(CENTER_ALIGNMENT);
        saveStatus.setAlignmentX(CENTER_ALIGNMENT);

        JPanel stats = new JPanel(new GridLayout(1, 3, 9, 0));
        stats.setOpaque(false);
        stats.add(statTile("Achievement", achievement));
        stats.add(statTile("Destroyer Defeated", destroyers));
        stats.add(statTile("Fire Extinguished", fires));

        JPanel actions = new JPanel(new GridLayout(1, 2, 9, 0));
        actions.setOpaque(false);
        actions.add(playAgain);
        actions.add(mainMenu);
        playAgain.addActionListener(e -> {
            if (presenter != null) {
                presenter.onPlayAgainClicked();
            }
        });
        mainMenu.addActionListener(e -> {
            if (presenter != null) {
                presenter.onMainMenuClicked();
            }
        });

        card.add(title);
        card.add(Box.createVerticalStrut(8));
        card.add(reason);
        card.add(Box.createVerticalStrut(23));
        card.add(stats);
        card.add(Box.createVerticalStrut(18));
        card.add(actions);
        card.add(Box.createVerticalStrut(10));
        card.add(saveStatus);
        add(card);
        disableActions();
    }

    void setPresenter(GameActions presenter) {
        this.presenter = presenter;
    }

    /** Menampilkan nilai sesi dari snapshot akhir dan menonaktifkan kedua aksi selama penyimpanan. */
    void showResult(GameSnapshot result, BufferedImage background) {
        arena = background;
        reason.setText(result.getGameOverReason());
        achievement.setText(Integer.toString(result.getAchievement()));
        destroyers.setText(Integer.toString(result.getDefeatedDestroyers()));
        fires.setText(Integer.toString(result.getExtinguishedFires()));
        saveStatus.setForeground(MUTED);
        saveStatus.setText("Menyimpan hasil sesi…");
        disableActions();
        repaint();
    }

    /** Mengizinkan kembali ke menu setelah proses simpan. Play Again hanya tersedia jika simpan berhasil. */
    void completeSave(boolean saved) {
        playAgain.setEnabled(saved);
        mainMenu.setEnabled(true);
        saveStatus.setForeground(saved ? MUTED : new Color(255, 186, 149));
        saveStatus.setText(saved ? "Hasil sesi tersimpan." : "Penyimpanan gagal dikonfirmasi.");
        if (saved) {
            playAgain.requestFocusInWindow();
        } else {
            mainMenu.requestFocusInWindow();
        }
    }

    /** Menonaktifkan aksi ketika Presenter sedang memuat leaderboard sebelum membuka menu. */
    void showMenuLoading() {
        disableActions();
        saveStatus.setForeground(MUTED);
        saveStatus.setText("Memuat leaderboard…");
    }

    private void disableActions() {
        playAgain.setEnabled(false);
        mainMenu.setEnabled(false);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            if (arena != null) {
                double scale = Math.max((double) getWidth() / arena.getWidth(), (double) getHeight() / arena.getHeight());
                int width = (int) Math.ceil(arena.getWidth() * scale);
                int height = (int) Math.ceil(arena.getHeight() * scale);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(arena, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
            }
            g.setColor(new Color(8, 21, 15, 159));
            g.fillRect(0, 0, getWidth(), getHeight());
        } finally {
            g.dispose();
        }
    }

    private static JPanel statTile(String caption, JLabel value) {
        JPanel tile = new JPanel();
        tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
        tile.setBackground(INK);
        tile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 1, 3, 1, STROKE),
                BorderFactory.createEmptyBorder(8, 8, 10, 8)));
        value.setAlignmentX(CENTER_ALIGNMENT);
        JLabel title = label(caption, 12, Font.BOLD, COPY);
        title.setAlignmentX(CENTER_ALIGNMENT);
        tile.add(value);
        tile.add(title);
        return tile;
    }

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(new Font(Font.MONOSPACED, style, size));
        label.setForeground(color);
        return label;
    }

    private static final class PixelTitle extends JLabel {
        // 5×7 glyphs untuk GAME OVER, termasuk spasi di tengah.
        private static final int[][] GLYPHS = {
            {14, 17, 16, 23, 17, 17, 14}, {14, 17, 17, 31, 17, 17, 17},
            {17, 27, 21, 21, 17, 17, 17}, {31, 16, 16, 30, 16, 16, 31},
            {0, 0, 0, 0, 0, 0, 0},
            {14, 17, 17, 17, 17, 17, 14}, {17, 17, 17, 17, 17, 10, 4},
            {31, 16, 16, 30, 16, 16, 31}, {30, 17, 17, 30, 20, 18, 17}
        };
        private static final int PIXEL = 7;
        private static final int WIDTH = (GLYPHS.length * 6 - 1) * PIXEL;

        PixelTitle() {
            super("GAME OVER", SwingConstants.CENTER);
            setPreferredSize(new Dimension(WIDTH + 72, 7 * PIXEL + 8));
            setMinimumSize(getPreferredSize());
            setMaximumSize(getPreferredSize());
        }

        @Override
        protected void paintComponent(Graphics g) {
            int startX = (getWidth() - WIDTH) / 2;
            g.setColor(INK);
            drawGlyphs(g, startX + 3, 5);
            g.setColor(LIME);
            drawGlyphs(g, startX, 1);
            g.setColor(STROKE);
            drawLeaf(g, startX - 24, 23, 1);
            drawLeaf(g, startX + WIDTH + 20, 23, -1);
        }

        private void drawLeaf(Graphics g, int x, int y, int direction) {
            g.fillRect(x, y, 4, 12);
            g.fillRect(x + 4 * direction, y - 4, 4, 12);
            g.fillRect(x + 8 * direction, y - 4, 4, 8);
        }

        private void drawGlyphs(Graphics g, int startX, int startY) {
            for (int letter = 0; letter < GLYPHS.length; letter++) {
                for (int row = 0; row < 7; row++) {
                    for (int col = 0; col < 5; col++) {
                        if ((GLYPHS[letter][row] & (16 >> col)) != 0) {
                            g.fillRect(startX + (letter * 6 + col) * PIXEL, startY + row * PIXEL, PIXEL, PIXEL);
                        }
                    }
                }
            }
        }
    }

    private static final class PixelButton extends JButton {
        private final boolean primary;

        PixelButton(String caption, boolean primary) {
            super(caption);
            this.primary = primary;
            setFont(new Font(Font.MONOSPACED, Font.BOLD, 15));
            setPreferredSize(new Dimension(164, 46));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            boolean pressed = getModel().isArmed() && getModel().isPressed();
            int top = pressed ? 4 : 0;
            int height = getHeight() - 4;
            g.setColor(INK);
            g.fillRect(0, 4, getWidth(), height);
            Color fill = primary ? LIME : new Color(54, 81, 59);
            if (!isEnabled()) {
                fill = new Color(49, 61, 49);
            } else if (getModel().isRollover()) {
                fill = fill.brighter();
            }
            g.setColor(fill);
            g.fillRect(0, top, getWidth(), height);
            g.setColor(hasFocus() && isEnabled() ? new Color(250, 242, 167) : STROKE);
            g.drawRect(0, top, getWidth() - 1, height - 1);
            if (hasFocus() && isEnabled()) {
                g.drawRect(2, top + 2, getWidth() - 5, height - 5);
            }
            g.setColor(!isEnabled() ? MUTED : primary ? INK : COPY);
            g.setFont(getFont());
            FontMetrics metrics = g.getFontMetrics();
            int x = (getWidth() - metrics.stringWidth(getText())) / 2;
            int baseline = top + (height - metrics.getHeight()) / 2 + metrics.getAscent();
            g.drawString(getText(), x, baseline);
        }
    }
}
