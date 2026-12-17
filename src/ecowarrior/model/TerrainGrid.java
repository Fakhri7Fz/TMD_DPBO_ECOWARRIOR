package ecowarrior.model;

import ecowarrior.model.GameSnapshot.TerrainState;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * File: TerrainGrid.java — Kelas TerrainGrid.
 * Peran: Komponen Model — kondisi terrain per petak.
 *
 * State dan waktu pemulihan per tile; dimutasi hanya di bawah lock GameWorld.
 */
final class TerrainGrid {
    private static final int MIN_PATCH_DISTANCE = 3;

    private final TerrainState[][] tiles;
    private final double[][] recoveryTimers;
    // Jumlah patch yang masih bisa dibakar; petak BURNING tidak termasuk.
    private int grassCount;

    TerrainGrid(int cols, int rows) {
        tiles = new TerrainState[rows][cols];
        recoveryTimers = new double[rows][cols];
        reset();
    }

    void reset() {
        for (int row = 0; row < tiles.length; row++) {
            Arrays.fill(tiles[row], TerrainState.GREEN_TERRAIN);
            Arrays.fill(recoveryTimers[row], 0.0);
        }
        grassCount = 0;
    }

    boolean isGrass(int col, int row) {
        return tiles[row][col] == TerrainState.GRASS;
    }

    boolean isBurning(int col, int row) {
        return tiles[row][col] == TerrainState.BURNING;
    }

    int getGrassCount() {
        return grassCount;
    }

    /**
     * Memeriksa terrain hijau dan jarak Manhattan dari patch lain.
     * Aturan obstacle dan okupansi diperiksa oleh GameWorld.
     */
    boolean canPlant(int col, int row) {
        if (tiles[row][col] != TerrainState.GREEN_TERRAIN) {
            return false;
        }
        for (int r = Math.max(0, row - MIN_PATCH_DISTANCE + 1);
                r < Math.min(tiles.length, row + MIN_PATCH_DISTANCE); r++) {
            int colRadius = MIN_PATCH_DISTANCE - 1 - Math.abs(r - row);
            for (int c = Math.max(0, col - colRadius);
                    c <= Math.min(tiles[r].length - 1, col + colRadius); c++) {
                if (isGrass(c, r)) {
                    return false;
                }
            }
        }
        return true;
    }

    void plant(int col, int row) {
        tiles[row][col] = TerrainState.GRASS;
        grassCount++;
    }

    void ignite(int col, int row) {
        tiles[row][col] = TerrainState.BURNING;
        grassCount--;
    }

    void scorch(int col, int row, double scorchedSeconds) {
        tiles[row][col] = TerrainState.SCORCHED;
        recoveryTimers[row][col] = scorchedSeconds;
    }

    // Petak hangus beralih ke pemulihan lalu hijau biasa, bukan langsung menjadi patch rumput.
    // Jika timer lewat nol dalam tick ini, selisih waktunya tetap diperhitungkan pada fase berikutnya.
    void updateRecovery(double deltaTime, double regrowingSeconds) {
        for (int r = 0; r < tiles.length; r++) {
            for (int c = 0; c < tiles[r].length; c++) {
                TerrainState state = tiles[r][c];
                if (state != TerrainState.SCORCHED && state != TerrainState.REGROWING) {
                    continue;
                }
                recoveryTimers[r][c] -= deltaTime;
                if (state == TerrainState.SCORCHED && recoveryTimers[r][c] <= 0.0) {
                    tiles[r][c] = TerrainState.REGROWING;
                    recoveryTimers[r][c] += regrowingSeconds;
                }
                if (recoveryTimers[r][c] <= 0.0) {
                    tiles[r][c] = TerrainState.GREEN_TERRAIN;
                    recoveryTimers[r][c] = 0.0;
                }
            }
        }
    }

    List<TerrainState> snapshot() {
        List<TerrainState> states = new ArrayList<>(tiles.length * tiles[0].length);
        for (TerrainState[] row : tiles) {
            states.addAll(Arrays.asList(row));
        }
        return states;
    }
}
