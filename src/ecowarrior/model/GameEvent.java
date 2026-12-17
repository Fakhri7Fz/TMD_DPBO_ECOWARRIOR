package ecowarrior.model;

/**
 * File: GameEvent.java — Enum GameEvent.
 * Peran: Data keluaran Model untuk kejadian simulasi.
 *
 * Kejadian simulasi untuk pemicu audio, terpisah dari snapshot rendering.
 * GameWorld menghimpun jenis kejadian dalam set sehingga jenis yang berulang
 * sebelum dibaca Presenter tidak selalu menghasilkan efek suara terpisah.
 */
public enum GameEvent {
    WARRIOR_DIED,
    DESTROYER_DEFEATED,
    /** Aksi penyalaan baru dimulai; petak belum berubah menjadi api. */
    IGNITION_STARTED,
    FIRE_EXTINGUISHED
}
