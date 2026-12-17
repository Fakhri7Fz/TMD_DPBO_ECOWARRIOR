package ecowarrior.model;

import java.util.Objects;
import java.util.function.BiPredicate;

/**
 * File: ArenaRules.java — Record ArenaRules.
 * Peran: Konfigurasi Model — batas statis layout.
 *
 * Aturan layout yang tetap selama satu sesi. GameWorld memeriksa unit, bunker,
 * proyektil, dan status terrain secara terpisah dari aturan ini.
 *
 * @param blocked bernilai true jika petak (kolom, baris) tidak dapat dilalui
 * @param grassEligible bernilai true jika layout mengizinkan patch rumput pada petak itu
 */
public record ArenaRules(BiPredicate<Integer, Integer> blocked, BiPredicate<Integer, Integer> grassEligible) {
    /** Aturan layout cadangan tanpa penghalang atau pembatas tanam tambahan. */
    public static final ArenaRules OPEN = new ArenaRules((col, row) -> false, (col, row) -> true);

    public ArenaRules {
        Objects.requireNonNull(blocked);
        Objects.requireNonNull(grassEligible);
    }
}
