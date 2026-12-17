package ecowarrior.view;

import ecowarrior.map.ArenaTheme;
import ecowarrior.map.ThemeAssets;
import ecowarrior.model.GameSnapshot;
import ecowarrior.model.GameSnapshot.TerrainState;
import ecowarrior.presenter.GameActions;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * File: GamePanel.java — Kelas GamePanel.
 * Peran: View — layar gameplay.
 *
 * Panel gameplay ECO WARRIOR dengan pendekatan MVP Strict Passive View.
 *
 * Tanggung jawab:
 * 1. Menampilkan HUD sesi (username, achievement, destroyer, fire, waktu, api aktif).
 * 2. Merender arena grid 16x12 (512x384 px logis) berdasarkan GameSnapshot yang diterima
 *    dari Presenter, tanpa mengakses GameWorld atau logika simulasi secara langsung.
 * 3. Meneruskan klik mouse pada area arena dan tombol Space (via Key Bindings) melalui GameActions.
 */
public class GamePanel extends JPanel {
    private static final Logger LOGGER = Logger.getLogger(GamePanel.class.getName());

    public static final int GRID_COLS = ArenaTheme.COLS;
    public static final int GRID_ROWS = ArenaTheme.ROWS;
    public static final int TILE_SIZE = ArenaTheme.TILE;
    public static final int ARENA_WIDTH = ArenaTheme.WIDTH;
    public static final int ARENA_HEIGHT = ArenaTheme.HEIGHT;

    private static final int SPRITE_SIZE = 32;
    private static final int SPRITE_OFFSET = (TILE_SIZE - SPRITE_SIZE) / 2;
    private static final int[] WALK_COLUMNS = {1, 0, 2, 0};
    private static final long FIRE_FRAME_INTERVAL_MS = 120L;
    private static final Color GRASS_FALLBACK = new Color(95, 176, 67);
    private static final Color DIRT_FALLBACK = new Color(147, 100, 65);
    private static final Color GREEN_TINT = new Color(18, 54, 37, 156);
    private static final Color BURNING_TINT = new Color(103, 34, 18, 175);
    private static final Color SCORCHED_TINT = new Color(30, 25, 32, 202);
    private static final Color REGROWING_TINT = new Color(55, 86, 48, 95);
    private static final Color PATCH_EDGE = new Color(44, 96, 39);
    private static final Color SPROUT = new Color(162, 218, 108);
    private static final Color IGNITION_MARKER = new Color(255, 193, 78);

    private final JLabel playerLabel;
    private final JLabel achievementLabel;
    private final JLabel destroyerLabel;
    private final JLabel fireExtinguishedLabel;
    private final JLabel timerLabel;
    private final JLabel activeFireLabel;
    private final JLabel themeLabel;
    private final ArenaCanvas arenaCanvas;
    private final GridLayout hudLayout = new GridLayout(2, 4, 8, 2);
    private final ThemeAssets themeAssets;
    // Data visual tema sesi saat ini; null berarti renderer memakai aset klasik.
    private ThemeAssets.Art themeArt;

    private BufferedImage greenTerrainImage;
    private BufferedImage grassPatchImage;
    private BufferedImage scorchedTerrainImage;
    private BufferedImage regrowingTerrainImage;
    private BufferedImage fallbackGrassImage;
    private BufferedImage fallbackDirtImage;
    private BufferedImage ecoBunkerImage;
    private BufferedImage destroyerBunkerImage;
    private BufferedImage ecoWarriorSheet;
    private BufferedImage destroyerSheet;
    private BufferedImage[] fireFrames;

    private GameActions presenter;
    // Snapshot terbaru yang diterima di EDT, bukan referensi ke entitas simulasi.
    private GameSnapshot currentSnapshot;

    public GamePanel() {
        this(ThemeAssets.classic());
    }

    /** Membangun HUD dan kanvas, menerima cache gambar tema, lalu memuat sprite inti saat panel dibuat. */
    public GamePanel(ThemeAssets themeAssets) {
        this.themeAssets = themeAssets;
        setLayout(new BorderLayout(0, 3));
        setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        setBackground(new Color(34, 48, 38));

        // --- Bagian Atas: HUD Informasi Sesi ---
        JPanel hudPanel = new JPanel(hudLayout);
        hudPanel.setBackground(new Color(24, 34, 28));
        hudPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(74, 107, 82)),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)));

        Font hudFont = new Font("SansSerif", Font.BOLD, 13);
        playerLabel = createHudLabel("Pemain: -", hudFont, new Color(210, 240, 215));
        achievementLabel = createHudLabel("Achievement: 0", hudFont, new Color(255, 224, 130));
        destroyerLabel = createHudLabel("Destroyer: 0", hudFont, new Color(255, 168, 168));
        fireExtinguishedLabel = createHudLabel("Fire Padam: 0", hudFont, new Color(144, 224, 239));
        timerLabel = createHudLabel("Waktu: 90s", hudFont, Color.WHITE);
        activeFireLabel = createHudLabel("Api Aktif: 0/15", hudFont, new Color(255, 190, 118));
        themeLabel = createHudLabel("", hudFont.deriveFont(12f), new Color(210, 240, 215));

        hudPanel.add(playerLabel);
        hudPanel.add(achievementLabel);
        hudPanel.add(destroyerLabel);
        hudPanel.add(fireExtinguishedLabel);
        hudPanel.add(timerLabel);
        hudPanel.add(activeFireLabel);
        hudPanel.add(themeLabel);

        add(hudPanel, BorderLayout.NORTH);

        // --- Bagian Tengah: Kanvas arena resizable ---
        arenaCanvas = new ArenaCanvas();
        add(arenaCanvas, BorderLayout.CENTER);

        // --- Bagian Bawah: Petunjuk Kontrol Singkat ---
        JLabel hintLabel = new JLabel("Klik Destroyer/Api: Serang  |  SPACE: Menu  |  F11: Layar penuh");
        hintLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        hintLabel.setForeground(new Color(200, 215, 205));
        hintLabel.setHorizontalAlignment(JLabel.CENTER);
        add(hintLabel, BorderLayout.SOUTH);

        loadAssets();
        initKeyBindings();
    }

    @Override
    public void doLayout() {
        // Pada jendela lebar, satu baris HUD menyisakan tinggi tambahan untuk kanvas.
        hudLayout.setRows(getWidth() >= 960 ? 1 : 2);
        super.doLayout();
    }

    public void setPresenter(GameActions presenter) {
        this.presenter = presenter;
    }

    public void setActiveUsername(String username) {
        String name = (username == null || username.isBlank()) ? "-" : username.trim();
        playerLabel.setText("Pemain: " + name);
        playerLabel.setToolTipText(name);
    }

    /** Menerima pilihan tema dari Presenter tanpa mengubah aturan gameplay. */
    public void setArenaTheme(ArenaTheme theme) {
        themeArt = themeAssets.artFor(theme);
        themeLabel.setText(themeArt != null ? theme.title() : "");
    }

    /**
     * Menerima GameSnapshot terbaru dari Presenter (di EDT),
     * memperbarui label HUD, dan memicu repaint kanvas arena.
     */
    public void renderSnapshot(GameSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        this.currentSnapshot = snapshot;

        achievementLabel.setText("Achievement: " + snapshot.getAchievement());
        destroyerLabel.setText("Destroyer: " + snapshot.getDefeatedDestroyers());
        fireExtinguishedLabel.setText("Fire Padam: " + snapshot.getExtinguishedFires());
        timerLabel.setText("Waktu: " + (int) Math.ceil(snapshot.getRemainingSeconds()) + "s");
        activeFireLabel.setText("Api Aktif: " + snapshot.getActiveFires() + "/" + snapshot.getMaxActiveFires());

        arenaCanvas.repaint();
    }

    /** Render arena terakhir saja, tanpa HUD atau kontrol gameplay. Dipanggil di EDT. */
    BufferedImage captureArena(GameSnapshot snapshot) {
        BufferedImage image = new BufferedImage(ARENA_WIDTH, ARENA_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(arenaCanvas.getBackground());
            g.fillRect(0, 0, ARENA_WIDTH, ARENA_HEIGHT);
            arenaCanvas.drawArena(g, snapshot);
        } finally {
            g.dispose();
        }
        return image;
    }

    /** Mengembalikan true bila sprite inti tersedia; renderer tetap punya jalur cadangan jika tidak. */
    public boolean areCoreAssetsLoaded() {
        return greenTerrainImage != null
                && grassPatchImage != null
                && scorchedTerrainImage != null
                && regrowingTerrainImage != null
                && ecoBunkerImage != null
                && destroyerBunkerImage != null
                && ecoWarriorSheet != null
                && destroyerSheet != null
                && fireFrames != null;
    }

    private JLabel createHudLabel(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    private void loadAssets() {
        greenTerrainImage = loadTerrainTile("green_terrain.png");
        grassPatchImage = loadTerrainTile("grass_patch.png");
        scorchedTerrainImage = loadTerrainTile("scorched_terrain.png");
        regrowingTerrainImage = loadTerrainTile("regrowing_terrain.png");
        if (greenTerrainImage == null || grassPatchImage == null) {
            fallbackGrassImage = loadImage("environment/grass.png");
        }
        if (grassPatchImage == null || scorchedTerrainImage == null || regrowingTerrainImage == null) {
            fallbackDirtImage = loadImage("environment/dirt.png");
        }
        ecoBunkerImage = loadImage("buildings/eco_bunker.png");
        destroyerBunkerImage = loadImage("buildings/destroyer_bunker.png");

        ecoWarriorSheet = loadCharacterSheet("characters/eco_warrior.png");
        destroyerSheet = loadCharacterSheet("characters/destroyer.png");

        BufferedImage fireSheet = loadImage("effects/fire.png");
        if (fireSheet != null && fireSheet.getWidth() >= SPRITE_SIZE * 4 && fireSheet.getHeight() >= SPRITE_SIZE) {
            fireFrames = new BufferedImage[4];
            for (int i = 0; i < 4; i++) {
                fireFrames[i] = fireSheet.getSubimage(i * SPRITE_SIZE, 0, SPRITE_SIZE, SPRITE_SIZE);
            }
        }
    }

    private BufferedImage loadTerrainTile(String filename) {
        BufferedImage image = loadImage("environment/" + filename);
        if (image != null && (image.getWidth() != SPRITE_SIZE || image.getHeight() != SPRITE_SIZE)) {
            LOGGER.log(Level.WARNING, "Ukuran tile terrain bukan 32×32: " + filename);
            return null;
        }
        return image;
    }

    private BufferedImage loadCharacterSheet(String path) {
        BufferedImage sheet = loadImage(path);
        if (sheet != null && (sheet.getWidth() < 3 * SPRITE_SIZE || sheet.getHeight() < 4 * SPRITE_SIZE)) {
            LOGGER.log(Level.WARNING, "Ukuran sprite sheet karakter tidak valid: " + path);
            return null;
        }
        return sheet;
    }

    private BufferedImage loadImage(String relativePath) {
        File file = ThemeAssets.ASSET_ROOT.resolve(relativePath).toFile();
        if (!file.exists()) {
            LOGGER.log(Level.WARNING, "Aset gambar tidak ditemukan: " + file.getPath());
            return null;
        }
        try {
            BufferedImage image = ImageIO.read(file);
            if (image == null) {
                LOGGER.log(Level.WARNING, "Format aset gambar tidak didukung: " + file.getPath());
            }
            return image;
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Gagal membaca aset gambar: " + file.getPath(), e);
            return null;
        }
    }

    private void initKeyBindings() {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("SPACE"), "stopGameAction");
        getActionMap().put("stopGameAction", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (presenter != null) {
                    presenter.onSpacePressed();
                }
            }
        });
    }

    /** Kanvas merender arena pada buffer logis dan menerjemahkan klik menjadi petak. */
    private class ArenaCanvas extends JPanel {
        // Buffer digunakan ulang pada resolusi logis; ukuran panel hanya mengubah langkah penskalaan.
        private final BufferedImage buffer = new BufferedImage(ARENA_WIDTH, ARENA_HEIGHT, BufferedImage.TYPE_INT_RGB);

        ArenaCanvas() {
            setPreferredSize(new Dimension(ARENA_WIDTH, ARENA_HEIGHT));
            setMinimumSize(new Dimension(ARENA_WIDTH, ARENA_HEIGHT));
            setBackground(new Color(15, 24, 20));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    // Klik pada letterbox tidak dikirim ke Presenter sebagai serangan.
                    // Gunakan viewport yang sama dengan render agar klik akurat saat ukuran panel berubah.
                    Point cell = viewport().cellAt(e.getX(), e.getY());
                    if (presenter != null && cell != null) {
                        presenter.onArenaCellClicked(cell.x, cell.y);
                    }
                }
            });
        }

        private ArenaViewport viewport() {
            return ArenaViewport.fit(getWidth(), getHeight());
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (currentSnapshot == null) {
                return;
            }
            Graphics2D logical = buffer.createGraphics();
            try {
                drawArena(logical, currentSnapshot);
            } finally {
                logical.dispose();
            }
            Graphics2D g2d = (Graphics2D) g.create();
            try {
                ArenaViewport viewport = viewport();
                // Perbesar buffer logis tanpa mengaburkan tepi piksel sprite.
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g2d.drawImage(buffer, viewport.x(), viewport.y(), viewport.width(), viewport.height(), null);
            } finally {
                g2d.dispose();
            }
        }

        private void drawArena(Graphics2D g, GameSnapshot snapshot) {
            if (snapshot == null) {
                return;
            }
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            // Gambar dasar dan dekorasi lebih dulu agar unit, api, serta indikator tetap terlihat.
            if (themeArt != null) {
                g.drawImage(themeArt.ground(), 0, 0, null);
                drawDecorations(g, snapshot);
                drawBunkerPad(g, snapshot);
            }
            drawTerrain(g, snapshot);
            drawFires(g, snapshot);
            drawBunkers(g, snapshot);
            drawCharacters(g, snapshot);
            drawProjectiles(g, snapshot);
            drawIgnitionTargets(g, snapshot);
        }

        private void drawDecorations(Graphics2D g, GameSnapshot snapshot) {
            for (ThemeAssets.Decoration decoration : themeArt.decorations()) {
                if (canDraw(decoration, snapshot)) {
                    g.drawImage(decoration.image(), decoration.x(), decoration.y(), null);
                }
            }
        }

        // Sembunyikan dekorasi yang bertumpang tindih dengan bunker atau terrain dinamis; ini aturan render saja.
        private boolean canDraw(ThemeAssets.Decoration decoration, GameSnapshot snapshot) {
            for (int row = decoration.firstRow(); row <= decoration.lastRow(); row++) {
                for (int col = decoration.firstCol(); col <= decoration.lastCol(); col++) {
                    if (snapshot.getTerrainAt(col, row) != TerrainState.GREEN_TERRAIN
                            || isAt(snapshot.getWarriorBunker(), col, row)
                            || isAt(snapshot.getDestroyerBunker(), col, row)) {
                        return false;
                    }
                }
            }
            return true;
        }

        private boolean isAt(GameSnapshot.GridPos point, int col, int row) {
            return point != null && point.getCol() == col && point.getRow() == row;
        }

        // Susun pad 3×3 mengitari bunker aktual, lalu lewati bagian di luar arena atau pada terrain dinamis.
        private void drawBunkerPad(Graphics2D g, GameSnapshot snapshot) {
            GameSnapshot.GridPos eco = snapshot.getWarriorBunker();
            if (eco == null) {
                return;
            }
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int col = eco.getCol() + dx;
                    int row = eco.getRow() + dy;
                    if (col < 0 || row < 0 || col >= GRID_COLS || row >= GRID_ROWS
                            || snapshot.getTerrainAt(col, row) != TerrainState.GREEN_TERRAIN) {
                        continue;
                    }
                    int x = col * TILE_SIZE;
                    int y = row * TILE_SIZE;
                    int sx = (dx + 1) * TILE_SIZE;
                    int sy = (dy + 1) * TILE_SIZE;
                    g.drawImage(themeArt.ecoPad(), x, y, x + TILE_SIZE, y + TILE_SIZE,
                            sx, sy, sx + TILE_SIZE, sy + TILE_SIZE, null);
                }
            }
        }

        private void drawTerrain(Graphics2D g2d, GameSnapshot snap) {
            for (int r = 0; r < snap.getGridRows(); r++) {
                for (int c = 0; c < snap.getGridCols(); c++) {
                    int x = c * TILE_SIZE;
                    int y = r * TILE_SIZE;
                    TerrainState state = snap.getTerrainAt(c, r);
                    if (themeArt != null) {
                        if (state != TerrainState.GREEN_TERRAIN) {
                            List<BufferedImage> variants = switch (state) {
                                case GRASS, BURNING -> themeArt.grass();
                                case SCORCHED -> themeArt.scorched();
                                case REGROWING -> themeArt.regrowing();
                                case GREEN_TERRAIN -> throw new IllegalStateException();
                            };
                            g2d.drawImage(variants.get((c * 7 + r * 11) % variants.size()), x, y, null);
                        }
                        continue;
                    }
                    BufferedImage image = switch (state) {
                        case GREEN_TERRAIN -> greenTerrainImage;
                        case GRASS, BURNING -> grassPatchImage;
                        case SCORCHED -> scorchedTerrainImage;
                        case REGROWING -> regrowingTerrainImage;
                    };
                    if (image != null) {
                        g2d.drawImage(image, x, y, TILE_SIZE, TILE_SIZE, null);
                    } else {
                        drawTerrainFallback(g2d, state, x, y);
                    }
                }
            }
        }

        private void drawTerrainFallback(Graphics2D g2d, TerrainState state, int x, int y) {
            boolean green = state == TerrainState.GRASS || state == TerrainState.GREEN_TERRAIN;
            BufferedImage image = green ? fallbackGrassImage : fallbackDirtImage;
            if (image != null) {
                g2d.drawImage(image, x, y, TILE_SIZE, TILE_SIZE, null);
            } else {
                g2d.setColor(green ? GRASS_FALLBACK : DIRT_FALLBACK);
                g2d.fillRect(x, y, TILE_SIZE, TILE_SIZE);
            }
            g2d.setColor(switch (state) {
                case GRASS -> PATCH_EDGE;
                case GREEN_TERRAIN -> GREEN_TINT;
                case BURNING -> BURNING_TINT;
                case SCORCHED -> SCORCHED_TINT;
                case REGROWING -> REGROWING_TINT;
            });
            if (state == TerrainState.GRASS) {
                g2d.drawRect(x, y, TILE_SIZE - 1, TILE_SIZE - 1);
                return;
            }
            g2d.fillRect(x, y, TILE_SIZE, TILE_SIZE);
            if (state == TerrainState.REGROWING) {
                drawSprout(g2d, x + 12, y + 15);
                drawSprout(g2d, x + 27, y + 27);
            }
        }

        private void drawSprout(Graphics2D g2d, int x, int y) {
            g2d.setColor(SPROUT);
            g2d.fillRect(x, y, 2, 6);
            g2d.fillRect(x - 3, y + 1, 3, 2);
            g2d.fillRect(x + 2, y - 1, 3, 2);
        }

        private void drawIgnitionTargets(Graphics2D g2d, GameSnapshot snap) {
            g2d.setColor(IGNITION_MARKER);
            for (GameSnapshot.DestroyerState destroyer : snap.getDestroyers()) {
                GameSnapshot.GridPos target = destroyer.ignitionTarget();
                if (target != null) {
                    int x = target.getCol() * TILE_SIZE;
                    int y = target.getRow() * TILE_SIZE;
                    g2d.drawRect(x + 2, y + 2, TILE_SIZE - 5, TILE_SIZE - 5);
                    g2d.drawRect(x + 3, y + 3, TILE_SIZE - 7, TILE_SIZE - 7);
                }
            }
        }

        private void drawFires(Graphics2D g2d, GameSnapshot snap) {
            int frameIdx = (int) ((System.currentTimeMillis() / FIRE_FRAME_INTERVAL_MS) % 4);
            BufferedImage fireSprite = (fireFrames != null) ? fireFrames[frameIdx] : null;

            for (GameSnapshot.GridPos fire : snap.getFires()) {
                int x = fire.getCol() * TILE_SIZE + SPRITE_OFFSET;
                int y = fire.getRow() * TILE_SIZE + SPRITE_OFFSET;
                if (fireSprite != null) {
                    g2d.drawImage(fireSprite, x, y, SPRITE_SIZE, SPRITE_SIZE, null);
                } else {
                    g2d.setColor(new Color(255, 110, 20));
                    g2d.fillOval(x + 4, y + 4, SPRITE_SIZE - 8, SPRITE_SIZE - 8);
                }
            }
        }

        private void drawBunkers(Graphics2D g2d, GameSnapshot snap) {
            GameSnapshot.GridPos warriorBunker = snap.getWarriorBunker();
            if (warriorBunker != null) {
                int x = warriorBunker.getCol() * TILE_SIZE + SPRITE_OFFSET;
                int y = warriorBunker.getRow() * TILE_SIZE + SPRITE_OFFSET;
                if (ecoBunkerImage != null) {
                    g2d.drawImage(ecoBunkerImage, x, y, SPRITE_SIZE, SPRITE_SIZE, null);
                } else {
                    g2d.setColor(new Color(34, 150, 83));
                    g2d.fillRect(x, y, SPRITE_SIZE, SPRITE_SIZE);
                }
            }

            GameSnapshot.GridPos destroyerBunker = snap.getDestroyerBunker();
            if (destroyerBunker != null) {
                int x = destroyerBunker.getCol() * TILE_SIZE + SPRITE_OFFSET;
                int y = destroyerBunker.getRow() * TILE_SIZE + SPRITE_OFFSET;
                if (destroyerBunkerImage != null) {
                    g2d.drawImage(destroyerBunkerImage, x, y, SPRITE_SIZE, SPRITE_SIZE, null);
                } else {
                    g2d.setColor(new Color(145, 42, 42));
                    g2d.fillRect(x, y, SPRITE_SIZE, SPRITE_SIZE);
                }
            }
        }

        private void drawCharacters(Graphics2D g2d, GameSnapshot snap) {
            for (GameSnapshot.UnitState warrior : snap.getWarriors()) {
                drawCharacter(g2d, warrior, ecoWarriorSheet, new Color(66, 165, 245), false);
            }

            for (GameSnapshot.DestroyerState destroyer : snap.getDestroyers()) {
                drawCharacter(g2d, destroyer.unit(), destroyerSheet, new Color(229, 57, 53), destroyer.burning());
            }
        }

        private void drawCharacter(Graphics2D g2d, GameSnapshot.UnitState unit, BufferedImage sheet,
                Color fallback, boolean burning) {
            int x = (int) Math.round(unit.x() * TILE_SIZE - SPRITE_SIZE / 2.0);
            int y = (int) Math.round(unit.y() * TILE_SIZE - SPRITE_SIZE / 2.0);
            if (sheet != null) {
                // Baris sprite dipilih dari arah hadap, kolom dari fase berjalan yang dikirim Model.
                int frameColumn = unit.walking() ? WALK_COLUMNS[(int) (unit.walkPhase() * WALK_COLUMNS.length)] : 0;
                int frameRow = switch (unit.facing()) {
                    case DOWN -> 0;
                    case LEFT -> 1;
                    case RIGHT -> 2;
                    case UP -> 3;
                };
                int sourceX = frameColumn * SPRITE_SIZE;
                int sourceY = frameRow * SPRITE_SIZE;
                g2d.drawImage(sheet, x, y, x + SPRITE_SIZE, y + SPRITE_SIZE,
                        sourceX, sourceY, sourceX + SPRITE_SIZE, sourceY + SPRITE_SIZE, null);
            } else {
                g2d.setColor(fallback);
                g2d.fillOval(x + 3, y + 3, SPRITE_SIZE - 6, SPRITE_SIZE - 6);
            }

            // Penanda visual saat Destroyer berhenti untuk membakar tile.
            if (burning) {
                g2d.setColor(new Color(255, 160, 0));
                g2d.drawRect(x - 2, y - 2, SPRITE_SIZE + 3, SPRITE_SIZE + 3);
            }
        }

        private void drawProjectiles(Graphics2D g2d, GameSnapshot snap) {
            for (GameSnapshot.ProjectileState p : snap.getProjectiles()) {
                int centerX = (int) Math.round(p.getX() * TILE_SIZE);
                int centerY = (int) Math.round(p.getY() * TILE_SIZE);
                int radius = 7;

                g2d.setColor(new Color(30, 144, 255));
                g2d.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
                g2d.setColor(new Color(185, 235, 255));
                g2d.fillOval(centerX - 3, centerY - 3, 6, 6);
            }
        }
    }
}
