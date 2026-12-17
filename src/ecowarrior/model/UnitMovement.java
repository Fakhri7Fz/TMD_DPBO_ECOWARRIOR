package ecowarrior.model;

import ecowarrior.model.GameSnapshot.Facing;

/**
 * File: UnitMovement.java — Kelas UnitMovement.
 * Peran: Komponen Model — gerak dan keadaan animasi unit.
 *
 * Gerak satu langkah dari pusat tile ke pusat tile tetangga.
 * Koordinat kontinu diukur dalam tile: pusat tile (0, 0) adalah (0.5, 0.5).
 */
final class UnitMovement {
    private static final double WALK_CYCLE_SECONDS = 0.56;

    // Petak asal tetap sampai langkah selesai; koordinat aktual dihitung dari progres langkah.
    private int originCol;
    private int originRow;
    private Facing facing = Facing.DOWN;
    private double progress;
    // Waktu pada satu siklus animasi; snapshot mengubahnya menjadi fraksi untuk View.
    private double walkCycleTime;
    private boolean betweenCenters;
    private boolean walking;
    private int patrolStepsLeft;

    UnitMovement(int col, int row) {
        originCol = col;
        originRow = row;
    }

    double getX() {
        return originCol + 0.5 + facing.colOffset * progress;
    }

    double getY() {
        return originRow + 0.5 + facing.rowOffset * progress;
    }

    int getCol() {
        return (int) Math.floor(getX());
    }

    int getRow() {
        return (int) Math.floor(getY());
    }

    boolean isBetweenCenters() {
        return betweenCenters;
    }

    boolean reserves(int col, int row) {
        // Tahan kedua tile sampai langkah selesai: mencegah potong jalur dan tukar posisi.
        return (originCol == col && originRow == row)
                || (betweenCenters && originCol + facing.colOffset == col
                        && originRow + facing.rowOffset == row);
    }

    Facing getFacing() {
        return facing;
    }

    int getPatrolStepsLeft() {
        return patrolStepsLeft;
    }

    void startStep(Facing direction, int patrolSteps) {
        facing = direction;
        patrolStepsLeft = patrolSteps - 1;
        betweenCenters = true;
    }

    void faceWhileIdle(Facing direction) {
        facing = direction;
        idle();
    }

    /**
     * Memajukan langkah paling jauh sampai pusat petak tujuan.
     * Mengembalikan detik yang terpakai agar GameWorld dapat menangani sisa waktu pada langkah berikutnya.
     */
    double advance(double seconds, double tilesPerSecond) {
        double secondsToCenter = (1.0 - progress) / tilesPerSecond;
        double usedSeconds = Math.min(seconds, secondsToCenter);
        walkCycleTime = (walkCycleTime + usedSeconds) % WALK_CYCLE_SECONDS;
        walking = true;
        if (seconds >= secondsToCenter) {
            originCol += facing.colOffset;
            originRow += facing.rowOffset;
            progress = 0.0;
            betweenCenters = false;
        } else {
            progress += usedSeconds * tilesPerSecond;
        }
        return usedSeconds;
    }

    void idle() {
        walking = false;
        walkCycleTime = 0.0;
    }

    GameSnapshot.UnitState snapshot() {
        return new GameSnapshot.UnitState(getX(), getY(), facing, walking,
                walkCycleTime / WALK_CYCLE_SECONDS);
    }
}
