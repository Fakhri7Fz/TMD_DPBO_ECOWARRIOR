package ecowarrior.model;

/**
 * Representasi satu baris data pada tabel tachievement.
 * Class ini hanya berfungsi sebagai pembawa data (DTO) antara Model, Presenter, dan View
 * agar layer lain tidak perlu berinteraksi langsung dengan ResultSet SQL.
 */
public class AchievementRecord {
    private final String username;
    private final int destroyer;
    private final int fire;
    private final int achievement;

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
