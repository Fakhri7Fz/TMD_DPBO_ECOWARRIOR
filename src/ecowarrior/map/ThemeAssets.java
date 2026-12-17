package ecowarrior.map;

import static ecowarrior.map.ArenaTheme.*;

import ecowarrior.model.ArenaRules;
import ecowarrior.model.GameWorld;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;

/**
 * File: ThemeAssets.java — Kelas ThemeAssets.
 * Peran: Pemuatan aset dan konfigurasi map, bukan lapisan MVP.
 *
 * Membaca paket tema saat startup dan memisahkan hasilnya menjadi gambar untuk View
 * serta aturan layout untuk Model. Render dan pergantian sesi tidak membaca ulang berkas tema.
 */
public final class ThemeAssets {
    public static final Path ASSET_ROOT = Path.of("eco_warrior_assets", "assets");

    /** Posisi gambar dalam piksel logis dan rentang petak yang bersentuhan dengan area dekorasi. */
    public record Decoration(BufferedImage image, int x, int y, int firstCol, int firstRow,
            int lastCol, int lastRow) {}

    /** Lapisan dasar yang sudah dirakit, dekorasi, pad bunker, dan variasi gambar status terrain. */
    public record Art(BufferedImage ground, List<Decoration> decorations, BufferedImage ecoPad,
            List<BufferedImage> grass, List<BufferedImage> scorched, List<BufferedImage> regrowing) {}

    private final Map<ArenaTheme, Art> themes = new EnumMap<>(ArenaTheme.class);
    private final Map<ArenaTheme, Footprints> footprints = new EnumMap<>(ArenaTheme.class);
    // Pembatas tanam bersama yang digabungkan dengan footprint pada tema yang dipilih.
    private final boolean[][] grassAllowed = new boolean[ROWS][COLS];

    private ThemeAssets() {
        for (boolean[] row : grassAllowed) {
            Arrays.fill(row, true);
        }
    }

    /** Memuat ketiga tema. Jika paket gagal dibaca, mengembalikan paket klasik tanpa konfigurasi tema. */
    public static ThemeAssets load() {
        try {
            return new Loader(ASSET_ROOT).load();
        } catch (IOException | RuntimeException e) {
            Logger.getLogger(ThemeAssets.class.getName()).log(Level.WARNING,
                    "Paket tema tidak dapat dibaca; memakai arena klasik.", e);
            return classic();
        }
    }

    public static ThemeAssets classic() {
        return new ThemeAssets();
    }

    /** Mengembalikan gambar tema, atau null jika View harus menggunakan arena klasik. */
    public Art artFor(ArenaTheme theme) {
        return themes.get(theme);
    }

    /** Mengambil aturan penghalang dan kelayakan tanam statis tanpa memberikan gambar ke GameWorld. */
    public ArenaRules rulesFor(ArenaTheme theme) {
        Footprints cells = footprints.get(theme);
        return cells == null ? ArenaRules.OPEN : new ArenaRules(
                (col, row) -> cells.surface[row][col] != Surface.NON_BLOCKING,
                (col, row) -> grassAllowed[row][col] && !cells.noGrass[row][col]);
    }

    private enum Surface { NON_BLOCKING, BLOCKING, IMPASSABLE_TERRAIN }

    private static final class Footprints {
        private final Surface[][] surface = new Surface[ROWS][COLS];
        private final boolean[][] noGrass = new boolean[ROWS][COLS];

        Footprints() {
            for (Surface[] row : surface) {
                Arrays.fill(row, Surface.NON_BLOCKING);
            }
        }
    }

    private static final class Loader {
        // Daftar ini hanya mengelompokkan objek penghalang yang dipakai dalam layout.
        // Dekorasi lain seperti bunga, kerang, dan jejak ban tetap dapat dilalui.
        private static final Set<String> BLOCKING_PROPS = Set.of(
                "tropical_palm_coconut_young", "tropical_palm_coconut_b", "tropical_palm_coconut",
                "tropical_pandan", "tropical_bush_a", "tropical_bush_b", "tropical_driftwood_a",
                "tropical_driftwood_b", "tropical_searock", "tropical_agave",
                "forest_tree_large_b", "forest_tree_large", "forest_tree_large_c", "forest_tree_medium",
                "forest_fern_large", "forest_stump_mossy", "forest_rock_mossy_a",
                "forest_bush_a", "forest_bush_b", "forest_log_a", "forest_log_b",
                "mining_palm_oil", "mining_palm_oil_b", "mining_palm_oil_young", "mining_rock_a",
                "mining_barrels", "mining_excavator", "mining_fence", "mining_crate", "mining_cart",
                "mining_coal_pile", "mining_cut_logs", "mining_stump_a", "mining_stump_b");

        private final Path root;
        private final Map<String, Object> manifest;
        // Cache selama pemuatan: satu gambar bisa dirujuk oleh banyak petak dan tema.
        private final Map<String, BufferedImage> images = new HashMap<>();
        private final ThemeAssets pack = new ThemeAssets();

        Loader(Path root) throws IOException {
            this.root = root;
            manifest = AssetJson.read(root.resolve("themes/props_manifest.json"));
        }

        ThemeAssets load() throws IOException {
            List<BufferedImage> scorched = variants("core_scorched_terrain", "scorched_b", "scorched_c");
            List<BufferedImage> regrowing = variants("core_regrowing_terrain", "regrowing_b", "regrowing_c");
            for (ArenaTheme theme : values()) {
                String id = theme.assetId();
                Map<String, Object> layout = AssetJson.read(root.resolve("themes/layouts/" + id + "_layout.json"));
                Footprints cells = new Footprints();
                BufferedImage ground = readGround(layout, cells);
                List<Decoration> decorations = new ArrayList<>();
                addDecorations(layout, "decals", decorations, cells);
                addDecorations(layout, "props", decorations, cells);
                // Simpan footprint logis terpisah dari gambar agar collision tidak dihitung saat render.
                pack.footprints.put(theme, cells);
                // Layout contoh mengasumsikan letak dan ukuran bunker yang berbeda.
                // Renderer menempatkan gambar sembilan petak pada bunker Eco yang sebenarnya.
                pack.themes.put(theme, new Art(ground, List.copyOf(decorations), image(id + "_bunker_pad_set"),
                        variants(id + "_grass_overlay_a", id + "_grass_overlay_b", id + "_grass_overlay_c"),
                        scorched, regrowing));
            }
            return pack;
        }

        // Rakit gambar dasar dan potongan atlas sekali; isi aturan permukaan dari terrain pada layout.
        private BufferedImage readGround(Map<String, Object> layout, Footprints cells) throws IOException {
            List<?> rows = AssetJson.array(layout.get("ground"));
            if (rows.size() != ROWS || integer(layout.get("cols")) != COLS || integer(layout.get("tile")) != TILE
                    || integer(layout.get("rows")) != ROWS) {
                throw new IOException("Dimensi layout arena tidak sesuai");
            }
            BufferedImage ground = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = ground.createGraphics();
            try {
                for (int row = 0; row < ROWS; row++) {
                    List<?> groundRow = AssetJson.array(rows.get(row));
                    if (groundRow.size() != COLS) {
                        throw new IOException("Jumlah kolom ground tidak sesuai pada baris " + row);
                    }
                    for (int col = 0; col < COLS; col++) {
                        g.drawImage(image((String) groundRow.get(col)), col * TILE, row * TILE, null);
                    }
                }

                for (Object value : AssetJson.array(layout.get("terrain"))) {
                    Map<String, Object> overlay = AssetJson.object(value);
                    List<?> tile = AssetJson.array(overlay.get("tile"));
                    List<?> cell = AssetJson.array(overlay.get("cell"));
                    int col = coordinate(cell, 0);
                    int row = coordinate(cell, 1);
                    int sourceX = coordinate(tile, 0) * TILE;
                    int sourceY = coordinate(tile, 1) * TILE;
                    String key = (String) overlay.get("key");
                    BufferedImage sprite = image(key).getSubimage(sourceX, sourceY, TILE, TILE);
                    g.drawImage(sprite, col * TILE, row * TILE, null);
                    // Petak yang tidak cocok untuk rumput belum tentu menghalangi unit; cek keduanya terpisah.
                    if (incompatibleTerrain(key)) {
                        pack.grassAllowed[row][col] = false;
                    }
                    if (key.startsWith("tropical_water_") || key.startsWith("mining_pit_")) {
                        cells.surface[row][col] = Surface.IMPASSABLE_TERRAIN;
                    }
                }
            } finally {
                g.dispose();
            }
            return ground;
        }

        private static boolean incompatibleTerrain(String key) {
            return key.startsWith("tropical_water_") || key.startsWith("tropical_wetsand_")
                    || key.startsWith("mining_road_") || key.startsWith("mining_pit_")
                    || key.startsWith("mining_gravel_") || key.startsWith("mining_laterite_")
                    || key.startsWith("forest_clearing_");
        }

        private void addDecorations(Map<String, Object> layout, String layer, List<Decoration> output,
                Footprints cells) throws IOException {
            for (Object value : AssetJson.array(layout.get(layer))) {
                Map<String, Object> placement = AssetJson.object(value);
                String key = (String) placement.get("key");
                BufferedImage sprite = image(key);
                Map<String, Object> asset = asset(key);
                // Koordinat layout sudah menunjuk sudut kiri atas setelah anchor diterapkan.
                // Untuk cek tumpang tindih, gunakan batas gambar dari manifest, bukan padding PNG.
                int x = integer(placement.get("x"));
                int y = integer(placement.get("y"));
                Rectangle bounds = new Rectangle(x, y, sprite.getWidth(), sprite.getHeight());
                if (asset.containsKey("bbox")) {
                    List<?> box = AssetJson.array(asset.get("bbox"));
                    int left = coordinate(box, 0);
                    int top = coordinate(box, 1);
                    bounds.setBounds(x + left, y + top, coordinate(box, 2) - left, coordinate(box, 3) - top);
                }
                Rectangle clipped = bounds.intersection(new Rectangle(WIDTH, HEIGHT));
                if (clipped.isEmpty() || coversBunker(clipped)) {
                    continue;
                }
                Decoration decoration = new Decoration(sprite, x, y, clipped.x / TILE, clipped.y / TILE,
                        (clipped.x + clipped.width - 1) / TILE, (clipped.y + clipped.height - 1) / TILE);
                output.add(decoration);
                boolean blocking = BLOCKING_PROPS.contains(key);
                if (blocking) {
                    Rectangle solid = solidBounds(key, bounds).intersection(clipped);
                    markSolid(solid, cells);
                }
                if (blocking || key.startsWith("mining_rail_")) {
                    reserve(decoration, cells, key.startsWith("mining_rail_"));
                }
            }
        }

        private static boolean coversBunker(Rectangle bounds) {
            int y = GameWorld.BUNKER_ROW * TILE;
            return bounds.intersects(GameWorld.DESTROYER_BUNKER_COL * TILE, y, TILE, TILE)
                    || bounds.intersects(GameWorld.WARRIOR_BUNKER_COL * TILE, y, TILE, TILE);
        }

        private static void markSolid(Rectangle solid, Footprints cells) {
            if (!solid.isEmpty()) {
                for (int row = solid.y / TILE; row <= (solid.y + solid.height - 1) / TILE; row++) {
                    for (int col = solid.x / TILE; col <= (solid.x + solid.width - 1) / TILE; col++) {
                        if (cells.surface[row][col] == Surface.NON_BLOCKING) {
                            cells.surface[row][col] = Surface.BLOCKING;
                        }
                    }
                }
            }
        }

        // Bedakan area gambar untuk larangan tanam dari area fisik yang memblokir gerak.
        private static Rectangle solidBounds(String key, Rectangle bounds) {
            if (key.startsWith("forest_tree_") || key.startsWith("tropical_palm_coconut")
                    || key.startsWith("mining_palm_oil")) {
                // Batang dan pangkal adalah penghalang; tajuk yang menaunginya bukan dinding.
                int inset = bounds.width / 4;
                int canopy = bounds.height * 55 / 100;
                return new Rectangle(bounds.x + inset, bounds.y + canopy,
                        bounds.width - 2 * inset, bounds.height - canopy);
            }
            return bounds;
        }

        private void reserve(Decoration decoration, Footprints cells, boolean shared) {
            for (int row = decoration.firstRow(); row <= decoration.lastRow(); row++) {
                for (int col = decoration.firstCol(); col <= decoration.lastCol(); col++) {
                    cells.noGrass[row][col] = true;
                    if (shared) {
                        pack.grassAllowed[row][col] = false;
                    }
                }
            }
        }

        private List<BufferedImage> variants(String first, String second, String third) throws IOException {
            return List.of(image(first), image(second), image(third));
        }

        private Map<String, Object> asset(String key) throws IOException {
            if (!manifest.containsKey(key)) {
                throw new IOException("Kunci aset tidak dikenal: " + key);
            }
            return AssetJson.object(manifest.get(key));
        }

        private BufferedImage image(String key) throws IOException {
            BufferedImage existing = images.get(key);
            if (existing != null) {
                return existing;
            }
            Map<String, Object> asset = asset(key);
            Path file = root.resolve((String) asset.get("file")).normalize();
            if (!file.startsWith(root)) {
                throw new IOException("Path di luar direktori aset: " + file);
            }
            BufferedImage image = ImageIO.read(file.toFile());
            List<?> size = AssetJson.array(asset.get("size"));
            if (image == null || image.getWidth() != coordinate(size, 0) || image.getHeight() != coordinate(size, 1)) {
                throw new IOException("PNG tidak dapat dibaca atau ukurannya tidak sesuai manifest: " + file);
            }
            images.put(key, image);
            return image;
        }

        private static int coordinate(List<?> coordinates, int index) {
            return integer(coordinates.get(index));
        }

        private static int integer(Object value) {
            return ((Number) value).intValue();
        }
    }
}
