package ecowarrior.model;

import ecowarrior.model.GameSnapshot.Facing;
import ecowarrior.model.GameSnapshot.GridPos;
import java.util.ArrayDeque;
import java.util.function.BiPredicate;

/**
 * File: GrassTargeting.java — Kelas GrassTargeting.
 * Peran: Helper Model — rute Destroyer menuju rumput.
 *
 * BFS empat arah: yang dicari adalah tile pijakan di samping patch, bukan patch itu sendiri.
 */
final class GrassTargeting {
    private static final Facing[] DIRECTIONS = Facing.values();

    // nextStep null berarti titik mulai sudah bersebelahan dengan target.
    record Route(GridPos target, Facing nextStep, Facing towardPatch) {}

    private record Visit(int col, int row, Facing firstStep) {}

    /**
     * Menelusuri petak yang bisa dipijak, lalu mencari rumput di sebelahnya.
     * Pertahankan target lama jika masih terjangkau; jika tidak, gunakan alternatif terdekat
     * atau kembalikan null. Rute hanya menyimpan langkah pertama untuk dievaluasi lagi di petak berikutnya.
     */
    static Route findRoute(int cols, int rows, UnitMovement movement, GridPos preferred,
            BiPredicate<Integer, Integer> occupied, BiPredicate<Integer, Integer> availableGrass) {
        boolean[][] visited = new boolean[rows][cols];
        ArrayDeque<Visit> frontier = new ArrayDeque<>();
        int startCol = movement.getCol();
        int startRow = movement.getRow();
        frontier.addLast(new Visit(startCol, startRow, null));
        visited[startRow][startCol] = true;
        // Alternatif pertama pada BFS adalah yang terdekat, tetapi target lama masih dicari.
        Route nearestAlternative = null;

        while (!frontier.isEmpty()) {
            Visit tile = frontier.removeFirst();
            for (int offset = 0; offset < DIRECTIONS.length; offset++) {
                // Jika panjang rute sama, coba arah hadap lebih dulu untuk mengurangi belokan.
                Facing direction = DIRECTIONS[(movement.getFacing().ordinal() + offset) % DIRECTIONS.length];
                int col = tile.col() + direction.colOffset;
                int row = tile.row() + direction.rowOffset;
                if (col < 0 || col >= cols || row < 0 || row >= rows) {
                    continue;
                }
                if (preferred != null && preferred.getCol() == col && preferred.getRow() == row) {
                    return new Route(preferred, tile.firstStep(), direction);
                }
                if (nearestAlternative == null && availableGrass.test(col, row)) {
                    nearestAlternative = new Route(new GridPos(col, row), tile.firstStep(), direction);
                    if (preferred == null) {
                        return nearestAlternative;
                    }
                }
                if (!visited[row][col] && !occupied.test(col, row)) {
                    visited[row][col] = true;
                    Facing firstStep = tile.firstStep() == null ? direction : tile.firstStep();
                    frontier.addLast(new Visit(col, row, firstStep));
                }
            }
        }
        return nearestAlternative;
    }

    private GrassTargeting() {}
}
