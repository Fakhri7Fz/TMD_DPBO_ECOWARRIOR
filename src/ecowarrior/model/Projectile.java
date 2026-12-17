package ecowarrior.model;

/**
 * File: Projectile.java — Kelas Projectile.
 * Peran: Entitas Model — proyektil air.
 *
 * Merepresentasikan proyektil air yang ditembakkan oleh Eco Warrior.
 * Proyektil bergerak lurus (non-homing) menuju koordinat target saat klik dilakukan.
 * Jika target berpindah sebelum proyektil tiba di koordinat tujuan, serangan dapat meleset.
 */
public class Projectile {
    // Radius tetesan dalam satuan tile untuk cek spawn rumput, bukan radius benturan tempur.
    private static final double TILE_OVERLAP_RADIUS = 7.0 / 32.0;
    private double x;
    private double y;
    private final double vx;
    private final double vy;
    private final double totalDistance;
    private double traveledDistance;
    private boolean active;

    /**
     * Membentuk kecepatan tetap menuju titik tujuan dengan satuan tile per detik.
     * Titik awal dan tujuan yang hampir sama menghasilkan proyektil nonaktif.
     */
    public Projectile(double startX, double startY, double targetX, double targetY, double speedTilesPerSecond) {
        this.x = startX;
        this.y = startY;

        double dx = targetX - startX;
        double dy = targetY - startY;
        this.totalDistance = Math.hypot(dx, dy);
        this.traveledDistance = 0.0;

        if (this.totalDistance > 1e-6) {
            this.vx = (dx / this.totalDistance) * speedTilesPerSecond;
            this.vy = (dy / this.totalDistance) * speedTilesPerSecond;
            this.active = true;
        } else {
            this.vx = 0.0;
            this.vy = 0.0;
            this.active = false;
        }
    }

    /**
     * Memperbarui posisi tanpa melewati koordinat target.
     *
     * @param deltaTime waktu yang tersedia pada tick ini, dalam detik
     * @return bagian dari tick yang ditempuh sebelum proyektil mencapai target
     */
    public double updatePosition(double deltaTime) {
        if (!active) {
            return 0.0;
        }
        double stepX = vx * deltaTime;
        double stepY = vy * deltaTime;
        double stepDistance = Math.hypot(stepX, stepY);
        double remainingDistance = totalDistance - traveledDistance;
        if (stepDistance >= remainingDistance && stepDistance > 0.0) {
            double fraction = remainingDistance / stepDistance;
            x += stepX * fraction;
            y += stepY * fraction;
            traveledDistance = totalDistance;
            return fraction;
        }
        x += stepX;
        y += stepY;
        traveledDistance += stepDistance;
        return 1.0;
    }

    /** Menandai akhir lintasan walaupun tidak ada Destroyer atau api yang terkena. */
    public boolean hasReachedTargetCoordinate() {
        return traveledDistance >= totalDistance;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public boolean isActive() {
        return active;
    }

    boolean overlapsTile(int col, int row) {
        // Untuk spawn rumput, tetesan yang melintasi tepi dapat menempati kedua petak.
        double dx = x - Math.clamp(x, col, col + 1.0);
        double dy = y - Math.clamp(y, row, row + 1.0);
        return dx * dx + dy * dy <= TILE_OVERLAP_RADIUS * TILE_OVERLAP_RADIUS;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
