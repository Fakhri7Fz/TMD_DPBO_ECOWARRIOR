package ecowarrior.map;

import java.util.random.RandomGenerator;

/**
 * File: ArenaTheme.java — Enum ArenaTheme.
 * Peran: Konfigurasi tema dan geometri arena, bukan lapisan MVP.
 *
 * Tema menentukan aset dan bentuk arena. Aturan gerak, pertarungan, dan skor
 * tetap dijalankan oleh GameWorld yang sama.
 */
public enum ArenaTheme {
    TROPICAL("tropical", "Tropical Island"),
    FOREST("forest", "Deep Forest"),
    MINING("mining", "Palm Oil & Mining");

    // Geometri logis bersama untuk layout, buffer render, dan pemetaan klik.
    public static final int COLS = 16;
    public static final int ROWS = 12;
    public static final int TILE = 32;
    public static final int WIDTH = COLS * TILE;
    public static final int HEIGHT = ROWS * TILE;

    private final String assetId;
    private final String title;

    ArenaTheme(String assetId, String title) {
        this.assetId = assetId;
        this.title = title;
    }

    /** Mengembalikan awalan nama layout dan kunci aset tema. */
    public String assetId() {
        return assetId;
    }

    public String title() {
        return title;
    }

    /**
     * Mengundi satu tema secara merata. Presenter memanggilnya sekali setiap sesi baru.
     *
     * @param random sumber angka acak khusus pemilihan tema
     * @return tema untuk sesi yang akan dimulai
     */
    public static ArenaTheme select(RandomGenerator random) {
        ArenaTheme[] themes = values();
        return themes[random.nextInt(themes.length)];
    }
}
