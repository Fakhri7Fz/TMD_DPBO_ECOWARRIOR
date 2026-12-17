package ecowarrior.model;

/**
 * Merepresentasikan bunker penghasil unit (Warrior atau Destroyer) pada arena grid.
 * Bunker bertanggung jawab melacak jeda waktu respawn agar unit pengganti
 * hanya muncul setelah delay tertentu dan tidak melebihi batas maksimum unit hidup.
 */
public class Bunker {
    public enum Side {
        WARRIOR,
        DESTROYER
    }

    private final int col;
    private final int row;
    private final Side side;
    private final int maxUnits;
    private final double respawnDelaySeconds;
    // Waktu yang terkumpul saat kubu masih memiliki slot unit kosong, dalam detik.
    private double respawnTimer;

    /** Menetapkan posisi dan kubu bunker serta batas unit dan jeda respawn dalam detik. */
    public Bunker(int col, int row, Side side, int maxUnits, double respawnDelaySeconds) {
        this.col = col;
        this.row = row;
        this.side = side;
        this.maxUnits = maxUnits;
        this.respawnDelaySeconds = respawnDelaySeconds;
        this.respawnTimer = 0.0;
    }

    /**
     * Memperbarui timer respawn berdasarkan deltaTime.
     * Timer hanya berjalan jika jumlah unit hidup saat ini masih di bawah batas maksimum.
     *
     * @return true jika bunker siap memunculkan satu unit baru pada tick ini
     */
    public boolean updateAndCheckSpawn(double deltaTime, int aliveUnitCount) {
        if (aliveUnitCount >= maxUnits) {
            respawnTimer = 0.0;
            return false;
        }

        respawnTimer += deltaTime;
        if (respawnTimer >= respawnDelaySeconds) {
            respawnTimer -= respawnDelaySeconds;
            return true;
        }
        return false;
    }

    /** Mengosongkan waktu yang terkumpul ketika GameWorld menyiapkan sesi baru. */
    public void resetTimer() {
        this.respawnTimer = 0.0;
    }

    public int getCol() {
        return col;
    }

    public int getRow() {
        return row;
    }

    public Side getSide() {
        return side;
    }

    public int getMaxUnits() {
        return maxUnits;
    }
}
