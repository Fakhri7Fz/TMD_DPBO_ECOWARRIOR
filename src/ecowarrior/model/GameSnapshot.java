package ecowarrior.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * File: GameSnapshot.java — Kelas GameSnapshot.
 * Peran: DTO Model — data sesi yang diteruskan Presenter ke View.
 *
 * Data Transfer Object (DTO) yang bersifat immutable untuk mengirim kondisi permainan
 * dari GameWorld ke View (melalui GamePresenter).
 *
 * View hanya boleh membaca GameSnapshot dan tidak memiliki akses untuk mengubah
 * state internal GameWorld maupun daftar entitas di dalamnya.
 */
public class GameSnapshot {
    /** Posisi petak diskret, digunakan untuk bunker, api, dan target penyalaan. */
    public static final class GridPos {
        private final int col;
        private final int row;

        public GridPos(int col, int row) {
            this.col = col;
            this.row = row;
        }

        public int getCol() {
            return col;
        }

        public int getRow() {
            return row;
        }
    }

    /** Arah hadap berikut perubahan kolom dan baris untuk gerakan satu petak. */
    public enum Facing {
        DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0), UP(0, -1);

        final int colOffset;
        final int rowOffset;

        Facing(int colOffset, int rowOffset) {
            this.colOffset = colOffset;
            this.rowOffset = rowOffset;
        }
    }

    public enum TerrainState {
        GRASS, BURNING, SCORCHED, REGROWING, GREEN_TERRAIN
    }

    /** Posisi pusat dalam tile dan fase animasi berjalan (0 inklusif sampai 1 eksklusif). */
    public record UnitState(double x, double y, Facing facing, boolean walking, double walkPhase) {}

    /** Data khusus Destroyer. Target penyalaan dikirim hanya saat unit sedang membakar. */
    public record DestroyerState(UnitState unit, GridPos ignitionTarget) {
        public boolean burning() {
            return ignitionTarget != null;
        }
    }

    /** Posisi kontinu proyektil untuk menggambar, tanpa objek Projectile milik simulasi. */
    public static final class ProjectileState {
        private final double x;
        private final double y;

        public ProjectileState(double x, double y) {
            this.x = x;
            this.y = y;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }
    }

    private final int gridCols;
    private final int gridRows;
    private final GridPos warriorBunker;
    private final GridPos destroyerBunker;
    // Daftar terrain disusun per baris dari kiri ke kanan, tanpa mengirim grid yang bisa diubah.
    private final List<TerrainState> terrain;
    private final List<UnitState> warriors;
    private final List<DestroyerState> destroyers;
    private final List<GridPos> fires;
    private final List<ProjectileState> projectiles;
    private final double remainingSeconds;
    private final int defeatedDestroyers;
    private final int extinguishedFires;
    private final int activeFires;
    private final int maxActiveFires;
    private final int achievement;
    private final boolean gameOver;
    private final String gameOverReason;

    /**
     * Menyalin daftar masukan agar render dan layar hasil tidak membaca koleksi yang sedang berubah.
     * Statistik yang disimpan adalah hasil sesi ini, bukan total leaderboard.
     */
    public GameSnapshot(
            int gridCols,
            int gridRows,
            GridPos warriorBunker,
            GridPos destroyerBunker,
            List<TerrainState> terrain,
            List<UnitState> warriors,
            List<DestroyerState> destroyers,
            List<GridPos> fires,
            List<ProjectileState> projectiles,
            double remainingSeconds,
            int defeatedDestroyers,
            int extinguishedFires,
            int activeFires,
            int maxActiveFires,
            int achievement,
            boolean gameOver,
            String gameOverReason) {
        this.gridCols = gridCols;
        this.gridRows = gridRows;
        this.warriorBunker = warriorBunker;
        this.destroyerBunker = destroyerBunker;
        this.terrain = List.copyOf(terrain);
        this.warriors = Collections.unmodifiableList(new ArrayList<>(warriors));
        this.destroyers = Collections.unmodifiableList(new ArrayList<>(destroyers));
        this.fires = Collections.unmodifiableList(new ArrayList<>(fires));
        this.projectiles = Collections.unmodifiableList(new ArrayList<>(projectiles));
        this.remainingSeconds = remainingSeconds;
        this.defeatedDestroyers = defeatedDestroyers;
        this.extinguishedFires = extinguishedFires;
        this.activeFires = activeFires;
        this.maxActiveFires = maxActiveFires;
        this.achievement = achievement;
        this.gameOver = gameOver;
        this.gameOverReason = gameOverReason;
    }

    public int getGridCols() {
        return gridCols;
    }

    public int getGridRows() {
        return gridRows;
    }

    public GridPos getWarriorBunker() {
        return warriorBunker;
    }

    public GridPos getDestroyerBunker() {
        return destroyerBunker;
    }

    /** Mengambil status terrain pada kolom dan baris yang berada di dalam ukuran snapshot. */
    public TerrainState getTerrainAt(int col, int row) {
        return terrain.get(row * gridCols + col);
    }

    public List<UnitState> getWarriors() {
        return warriors;
    }

    public List<DestroyerState> getDestroyers() {
        return destroyers;
    }

    public List<GridPos> getFires() {
        return fires;
    }

    public List<ProjectileState> getProjectiles() {
        return projectiles;
    }

    public double getRemainingSeconds() {
        return remainingSeconds;
    }

    public int getDefeatedDestroyers() {
        return defeatedDestroyers;
    }

    public int getExtinguishedFires() {
        return extinguishedFires;
    }

    public int getActiveFires() {
        return activeFires;
    }

    public int getMaxActiveFires() {
        return maxActiveFires;
    }

    public int getAchievement() {
        return achievement;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public String getGameOverReason() {
        return gameOverReason;
    }
}
