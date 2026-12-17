package ecowarrior.model;

import java.util.Set;

/** Operasi simulasi yang diperlukan Presenter dan loop permainan. */
public interface GameSimulation {
    void resetWorld(ArenaRules rules);

    /** Memajukan simulasi sebesar deltaTime dalam detik. */
    void update(double deltaTime);

    GameSnapshot createSnapshot();

    boolean commandAttackAt(int col, int row);

    boolean isGameOver();

    /** Mengambil dan mengosongkan kejadian simulasi yang tertunda. */
    Set<GameEvent> drainEvents();

    int getActiveFireCount();
}
