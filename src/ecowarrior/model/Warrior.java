package ecowarrior.model;

/**
 * Merepresentasikan unit Eco Warrior pada arena berbasis grid.
 * Warrior bergerak otomatis 4 arah, mati jika menginjak tile Fire,
 * dan menembakkan proyektil air hanya ketika diperintahkan oleh klik pemain.
 */
public class Warrior {
    // Komposisi: UnitMovement menyimpan posisi dan animasi; GameWorld menentukan gerakan dan tembakan.
    private final UnitMovement movement;
    private boolean alive;

    /** Membuat Warrior hidup pada pusat petak yang dipilih oleh GameWorld. */
    public Warrior(int col, int row) {
        this.movement = new UnitMovement(col, row);
        this.alive = true;
    }

    UnitMovement movement() {
        return movement;
    }

    /**
     * Menghitung jarak kuadrat (Euclidean squared) ke koordinat grid target
     * untuk memilih Warrior terdekat tanpa operasi akar kuadrat yang tidak perlu.
     */
    public double distanceSquaredTo(int targetCol, int targetRow) {
        double dx = movement.getX() - (targetCol + 0.5);
        double dy = movement.getY() - (targetRow + 0.5);
        return dx * dx + dy * dy;
    }

    public int getCol() {
        return movement.getCol();
    }

    public int getRow() {
        return movement.getRow();
    }

    public boolean isAlive() {
        return alive;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }
}
