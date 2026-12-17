package ecowarrior.model;

/**
 * File: AchievementRecord.java — Kelas AchievementRecord.
 * Peran: DTO Model untuk data leaderboard.
 *
 * Representasi satu baris data pada tabel tachievement.
 * Class ini hanya berfungsi sebagai pembawa data (DTO) antara Model, Presenter, dan View
 * agar layer lain tidak perlu berinteraksi langsung dengan ResultSet SQL.
 */
public class AchievementRecord {
    // Satu baris menyimpan total lintas sesi, bukan statistik dari GameSnapshot.
    private final String username;
    private final int destroyer;
    private final int fire;
    private final int achievement;

    /**
     * Membungkus hasil pembacaan leaderboard tanpa membawa koneksi atau ResultSet ke View.
     *
     * @param username nama pemain pada tabel
     * @param destroyer total Destroyer yang dikalahkan
     * @param fire total titik api yang dipadamkan
     * @param achievement total poin pemain
     */
    public AchievementRecord(String username, int destroyer, int fire, int achievement) {
        this.username = username;
        this.destroyer = destroyer;
        this.fire = fire;
        this.achievement = achievement;
    }

    public String getUsername() {
        return username;
    }

    public int getDestroyer() {
        return destroyer;
    }

    public int getFire() {
        return fire;
    }

    public int getAchievement() {
        return achievement;
    }
}
