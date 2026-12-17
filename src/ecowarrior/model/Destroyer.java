package ecowarrior.model;

import ecowarrior.model.GameSnapshot.GridPos;

/**
 * File: Destroyer.java — Kelas Destroyer.
 * Peran: Entitas Model — unit kubu Destroyer.
 *
 * Menyimpan status hidup, gerak, target rumput, serta waktu cooldown dan progres penyalaan.
 * GameWorld memilih rute dan membuat api hanya jika aksi selesai dan target masih valid.
 */
public class Destroyer {
    private final UnitMovement movement;
    // Pusat unit sebelum gerakan tick ini, untuk menguji benturan relatif dengan proyektil.
    private double previousX;
    private double previousY;
    // Waktu sejak pembakaran selesai; terpisah dari durasi aksi pembakaran yang sedang berjalan.
    private double burnCooldownTimer;
    private boolean burning;
    private double burnProgressTimer;
    private GridPos grassTarget;
    private boolean alive;

    /** Membuat unit hidup di pusat petak spawn dengan timer pembakaran belum terisi. */
    public Destroyer(int col, int row) {
        this.movement = new UnitMovement(col, row);
        rememberPosition();
        this.burnCooldownTimer = 0.0;
        this.burning = false;
        this.burnProgressTimer = 0.0;
        this.alive = true;
    }

    /**
     * Memperbarui timer cooldown pembakaran saat Destroyer sedang tidak membakar.
     */
    public void updateBurnCooldown(double deltaTime) {
        if (!burning) {
            burnCooldownTimer += deltaTime;
        }
    }

    /** Mengembalikan true jika aksi baru boleh dimulai menurut ambang cooldown dalam detik. */
    public boolean isBurnCooldownReady(double burnCooldownSeconds) {
        return !burning && burnCooldownTimer >= burnCooldownSeconds;
    }

    /** Memulai aksi penyalaan dan menghentikan animasi berjalan. Api baru dibuat oleh GameWorld jika aksi selesai. */
    public void startBurning() {
        this.burning = true;
        this.burnProgressTimer = 0.0;
        movement.idle();
    }

    void updateBurningProgress(double deltaTime) {
        burnProgressTimer += deltaTime;
    }

    boolean isIgnitionReady(double durationSeconds) {
        return burning && burnProgressTimer >= durationSeconds;
    }

    /** Mengakhiri aksi, melepas target, dan memulai ulang cooldown. */
    public void finishBurning() {
        releaseTarget();
        this.burnCooldownTimer = 0.0;
    }

    void releaseTarget() {
        this.grassTarget = null;
        this.burning = false;
        this.burnProgressTimer = 0.0;
    }

    GridPos getGrassTarget() {
        return grassTarget;
    }

    void setGrassTarget(GridPos grassTarget) {
        this.grassTarget = grassTarget;
    }

    UnitMovement movement() {
        return movement;
    }

    void rememberPosition() {
        previousX = movement.getX();
        previousY = movement.getY();
    }

    double getPreviousX() {
        return previousX;
    }

    double getPreviousY() {
        return previousY;
    }

    public int getCol() {
        return movement.getCol();
    }

    public int getRow() {
        return movement.getRow();
    }

    public boolean isBurning() {
        return burning;
    }

    public boolean isAlive() {
        return alive;
    }

    /** Mengubah status hidup. Kematian membatalkan pembakaran dan membebaskan target rumput. */
    public void setAlive(boolean alive) {
        this.alive = alive;
        if (!alive) {
            releaseTarget();
        }
    }
}
