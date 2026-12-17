package ecowarrior.view;

import ecowarrior.map.ArenaTheme;
import java.awt.Point;

/**
 * File: ArenaViewport.java — Record ArenaViewport.
 * Peran: Helper View — area render dan pemetaan klik.
 *
 * Persegi panjang terpusat yang dipakai bersama oleh renderer dan pemetaan klik.
 * Area kosong di sekitarnya adalah letterbox, bukan area simulasi.
 */
record ArenaViewport(int x, int y, int width, int height) {
    /** Mencari persegi panjang 4:3 terbesar di dalam kanvas gameplay, tanpa menghitung HUD. */
    static ArenaViewport fit(int availableWidth, int availableHeight) {
        // Skala tidak dibulatkan ke kelipatan resolusi logis agar lebih banyak ruang layar terpakai.
        int quarter = Math.max(0, Math.min(availableWidth / 4, availableHeight / 3));
        int width = quarter * 4;
        int height = quarter * 3;
        return new ArenaViewport((availableWidth - width) / 2, (availableHeight - height) / 2, width, height);
    }

    /** Memetakan klik dari koordinat kanvas ke kolom dan baris; mengembalikan null di luar arena. */
    Point cellAt(int mouseX, int mouseY) {
        int relativeX = mouseX - x;
        int relativeY = mouseY - y;
        if (relativeX < 0 || relativeY < 0 || relativeX >= width || relativeY >= height) {
            return null;
        }
        // Gunakan pusat piksel. Pada batas yang tepat, pilih indeks petak yang lebih kecil.
        int col = (int) (((2L * relativeX + 1) * ArenaTheme.COLS - 1) / (2L * width));
        int row = (int) (((2L * relativeY + 1) * ArenaTheme.ROWS - 1) / (2L * height));
        return new Point(col, row);
    }
}
