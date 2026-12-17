package ecowarrior.model;

/**
 * File: Fire.java — Kelas Fire.
 * Peran: Entitas Model — titik api pada arena.
 *
 * Merepresentasikan titik api aktif pada satu tile grid arena.
 * Titik api muncul dari proses pembakaran Destroyer, membahayakan Warrior yang menginjaknya,
 * dan padam apabila terkena proyektil air.
 */
public class Fire {
    private final int col;
    private final int row;
    private boolean active;

    /** Membuat titik api aktif pada petak yang telah ditentukan GameWorld. */
    public Fire(int col, int row) {
        this.col = col;
        this.row = row;
        this.active = true;
    }

    public int getCol() {
        return col;
    }

    public int getRow() {
        return row;
    }

    public boolean isActive() {
        return active;
    }

    /**
     * Menetapkan status titik api. Saat pemadaman, GameWorld juga mengubah terrain menjadi hangus
     * sebelum membuang titik api yang tidak aktif.
     */
    public void setActive(boolean active) {
        this.active = active;
    }
}
