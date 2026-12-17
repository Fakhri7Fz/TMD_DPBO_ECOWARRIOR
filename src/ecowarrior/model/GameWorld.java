package ecowarrior.model;

import ecowarrior.model.GameSnapshot.Facing;
import ecowarrior.model.GameSnapshot.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * File: GameWorld.java — Kelas GameWorld.
 * Peran: Model — aturan dan keadaan simulasi.
 *
 * Pusat simulasi dan aturan gameplay ECO WARRIOR (murni tanpa ketergantungan Swing/DB).
 *
 * Seluruh method publik yang membaca atau mengubah state dilindungi oleh "synchronized"
 * agar aman diakses bersamaan oleh GameLoop (worker thread) dan GamePresenter.
 * Untuk kebutuhan rendering di View, GameWorld menghasilkan GameSnapshot yang immutable.
 */
public class GameWorld implements GameSimulation {
    // --- Parameter arena & batas unit ---
    public static final int GRID_COLS = 16;
    public static final int GRID_ROWS = 12;
    public static final int BUNKER_ROW = GRID_ROWS / 2;
    public static final int DESTROYER_BUNKER_COL = 0;
    public static final int WARRIOR_BUNKER_COL = GRID_COLS - 1;
    public static final int MAX_WARRIORS = 5;
    public static final int MAX_DESTROYERS = 5;
    public static final int INITIAL_UNITS_PER_SIDE = 2;

    // --- Parameter aturan permainan (usulan nilai awal, mudah disesuaikan) ---
    public static final double GAME_DURATION_SECONDS = 90.0;
    public static final int MAX_ACTIVE_FIRES = 15;
    public static final double UNIT_SPEED_TILES_PER_SECOND = 1.35;
    public static final double DESTROYER_BURN_COOLDOWN_SECONDS = 4.0;
    public static final double DESTROYER_BURN_DURATION_SECONDS = 3.0;
    public static final double RESPAWN_DELAY_SECONDS = 3.0;
    public static final double MANUAL_ATTACK_COOLDOWN_SECONDS = 1.2;
    public static final double PROJECTILE_SPEED_TILES_PER_SECOND = 8.0;
    public static final double PROJECTILE_HIT_RADIUS_TILES = 0.55;
    public static final int INITIAL_GRASS_PATCHES = 12;
    public static final int MAX_GRASS_PATCHES = 14;
    public static final double GRASS_SPAWN_INTERVAL_SECONDS = 2.5;
    public static final double SCORCHED_DURATION_SECONDS = 5.0;
    public static final double REGROWING_DURATION_SECONDS = 4.0;

    // --- Formula skor achievement sesi ---
    public static final int POINTS_PER_DESTROYER = 20;
    public static final int POINTS_PER_FIRE = 10;

    // Arah gerak 4 penjuru: atas, bawah, kiri, kanan
    private static final int[][] CARDINAL_DIRS = {
            {0, -1}, {0, 1}, {-1, 0}, {1, 0}
    };
    private static final Facing[] PATROL_DIRECTIONS = Facing.values();
    private static final int HOME_ZONE_COLS = 4;
    private static final int MIN_PATROL_STEPS = 3;
    private static final int PATROL_STEP_VARIATIONS = 4;
    private static final int INITIAL_PATCH_REGION_SIZE = 4;

    private final Random random;
    private final Bunker destroyerBunker;
    private final Bunker warriorBunker;

    private final List<Warrior> warriors;
    private final List<Destroyer> destroyers;
    private final List<Fire> fires;
    private final List<Projectile> projectiles;
    private final TerrainGrid terrain = new TerrainGrid(GRID_COLS, GRID_ROWS);
    private final EnumSet<GameEvent> pendingEvents = EnumSet.noneOf(GameEvent.class);
    // Aturan dari tema dipasang saat reset; playable menyimpan wilayah terhubung terbesar.
    private ArenaRules arenaRules;
    private boolean[][] playable;

    private double remainingSeconds;
    private double grassSpawnTimer;
    private double manualAttackCooldownTimer;
    private int defeatedDestroyers;
    private int extinguishedFires;
    private int achievement;
    private boolean gameOver;
    private String gameOverReason;

    public GameWorld() {
        this(new Random());
    }

    /** Membuat arena awal dengan sumber acak yang disuntikkan agar eksperimen dapat diulang dengan seed yang sama. */
    public GameWorld(Random random) {
        this.random = random;
        // Kedua bunker berada pada sisi berlawanan (kiri dan kanan arena)
        this.destroyerBunker = new Bunker(DESTROYER_BUNKER_COL, BUNKER_ROW, Bunker.Side.DESTROYER,
                MAX_DESTROYERS, RESPAWN_DELAY_SECONDS);
        this.warriorBunker = new Bunker(WARRIOR_BUNKER_COL, BUNKER_ROW, Bunker.Side.WARRIOR,
                MAX_WARRIORS, RESPAWN_DELAY_SECONDS);

        this.warriors = new ArrayList<>();
        this.destroyers = new ArrayList<>();
        this.fires = new ArrayList<>();
        this.projectiles = new ArrayList<>();

        resetWorld();
    }

    /**
     * Mengatur ulang seluruh state arena untuk memulai sesi permainan baru.
     */
    public synchronized void resetWorld() {
        resetWorld(ArenaRules.OPEN);
    }

    /** Memulai sesi baru dengan filter tanam, tanpa menambah penghalang statis pada layout. */
    public synchronized void resetWorld(BiPredicate<Integer, Integer> grassEligible) {
        resetWorld(new ArenaRules(ArenaRules.OPEN.blocked(), grassEligible));
    }

    /**
     * Membangun wilayah yang dapat dimainkan dari aturan layout, lalu mengisi ulang unit,
     * terrain dan penghitung sesi. Unit dibuat lebih dulu agar rumput awal tidak muncul di posisi spawn.
     */
    @Override
    public synchronized void resetWorld(ArenaRules rules) {
        arenaRules = Objects.requireNonNull(rules);
        // Peta yang dipakai sesi ini dihitung dari layout sebelum unit dan rumput awal ditempatkan.
        playable = findPlayableRegion();
        warriors.clear();
        destroyers.clear();
        fires.clear();
        projectiles.clear();
        terrain.reset();
        pendingEvents.clear();
        grassSpawnTimer = 0.0;

        destroyerBunker.resetTimer();
        warriorBunker.resetTimer();

        remainingSeconds = GAME_DURATION_SECONDS;
        manualAttackCooldownTimer = 0.0;
        defeatedDestroyers = 0;
        extinguishedFires = 0;
        achievement = 0;
        gameOver = false;
        gameOverReason = "";

        for (int i = 0; i < INITIAL_UNITS_PER_SIDE; i++) {
            spawnUnitNearBunker(warriorBunker);
            spawnUnitNearBunker(destroyerBunker);
        }
        seedGrassPatches();
    }

    /**
     * Memajukan simulasi gameplay sebesar deltaTime (dalam detik).
     * Cooldown, respawn dan terrain diperbarui sebelum unit bergerak.
     * Tabrakan proyektil diproses sebelum percobaan penyalaan api diselesaikan.
     *
     * @param deltaTime selang waktu simulasi yang diberikan oleh GameLoop
     */
    @Override
    public synchronized void update(double deltaTime) {
        if (gameOver || deltaTime <= 0.0) {
            return;
        }

        // 1. Timer permainan (Game Over jika waktu habis)
        remainingSeconds -= deltaTime;
        if (remainingSeconds <= 0.0) {
            remainingSeconds = 0.0;
            gameOver = true;
            gameOverReason = "Waktu permainan habis";
            return;
        }

        // 2. Kurangi cooldown serangan manual
        if (manualAttackCooldownTimer > 0.0) {
            manualAttackCooldownTimer = Math.max(0.0, manualAttackCooldownTimer - deltaTime);
        }

        // 3. Cek respawn dari masing-masing bunker (tidak melebihi MAX_WARRIORS / MAX_DESTROYERS)
        if (warriorBunker.updateAndCheckSpawn(deltaTime, warriors.size())) {
            spawnUnitNearBunker(warriorBunker);
        }
        if (destroyerBunker.updateAndCheckSpawn(deltaTime, destroyers.size())) {
            spawnUnitNearBunker(destroyerBunker);
        }

        // 4. Perbarui terrain, lalu beri Destroyer kesempatan bergerak atau menyiapkan penyalaan.
        updateTerrain(deltaTime);
        updateDestroyers(deltaTime);

        // 5. Update Warrior (gerak otomatis & cek kematian bila menginjak api)
        updateWarriors(deltaTime);

        // 6. Update Projectile (gerak lurus ke koordinat klik & cek tabrakan)
        updateProjectiles(deltaTime);
        // Tembakan dalam tick ini masih bisa menggagalkan aksi penyalaan sebelum api dibuat.
        completeIgnitions();

        // 7. Hapus unit mati, api padam, dan proyektil nonaktif
        cleanupInactiveEntities();

        // 8. Cek Game Over jika jumlah api aktif mencapai batas maksimum
        if (fires.size() >= MAX_ACTIVE_FIRES) {
            gameOver = true;
            gameOverReason = "Batas titik api aktif tercapai";
        }
    }

    /**
     * Memerintahkan satu Warrior terdekat untuk menembakkan proyektil air
     * menuju koordinat tile yang diklik pemain.
     *
     * @param targetCol kolom petak yang diklik
     * @param targetRow baris petak yang diklik
     * @return true jika serangan berhasil diluncurkan, false jika diabaikan (cooldown/invalid)
     */
    @Override
    public synchronized boolean commandAttackAt(int targetCol, int targetRow) {
        if (gameOver || !isInsideGrid(targetCol, targetRow)) {
            return false;
        }
        // Klik selama cooldown manual diabaikan dan tidak diantrekan
        if (manualAttackCooldownTimer > 0.0) {
            return false;
        }

        Warrior nearest = findNearestAliveWarrior(targetCol, targetRow);
        if (nearest == null || (nearest.getCol() == targetCol && nearest.getRow() == targetRow)) {
            return false;
        }

        double startX = nearest.movement().getX();
        double startY = nearest.movement().getY();
        double targetX = targetCol + 0.5;
        double targetY = targetRow + 0.5;

        Projectile projectile = new Projectile(startX, startY, targetX, targetY, PROJECTILE_SPEED_TILES_PER_SECOND);
        if (!projectile.isActive()) {
            return false;
        }

        projectiles.add(projectile);
        manualAttackCooldownTimer = MANUAL_ATTACK_COOLDOWN_SECONDS;
        return true;
    }

    /**
     * Membuat salinan state permainan yang aman dan immutable untuk dirender oleh View.
     */
    @Override
    public synchronized GameSnapshot createSnapshot() {
        List<GameSnapshot.UnitState> warriorList = new ArrayList<>(warriors.size());
        for (Warrior w : warriors) {
            if (w.isAlive()) {
                warriorList.add(w.movement().snapshot());
            }
        }

        List<GameSnapshot.DestroyerState> destroyerList = new ArrayList<>(destroyers.size());
        for (Destroyer d : destroyers) {
            if (d.isAlive()) {
                GridPos ignitionTarget = d.isBurning() ? d.getGrassTarget() : null;
                destroyerList.add(new GameSnapshot.DestroyerState(d.movement().snapshot(), ignitionTarget));
            }
        }

        List<GameSnapshot.GridPos> fireList = new ArrayList<>(fires.size());
        for (Fire f : fires) {
            if (f.isActive()) {
                fireList.add(new GameSnapshot.GridPos(f.getCol(), f.getRow()));
            }
        }

        List<GameSnapshot.ProjectileState> projectileList = new ArrayList<>(projectiles.size());
        for (Projectile p : projectiles) {
            if (p.isActive()) {
                projectileList.add(new GameSnapshot.ProjectileState(p.getX(), p.getY()));
            }
        }

        return new GameSnapshot(
                GRID_COLS,
                GRID_ROWS,
                new GameSnapshot.GridPos(warriorBunker.getCol(), warriorBunker.getRow()),
                new GameSnapshot.GridPos(destroyerBunker.getCol(), destroyerBunker.getRow()),
                terrain.snapshot(),
                warriorList,
                destroyerList,
                fireList,
                projectileList,
                remainingSeconds,
                defeatedDestroyers,
                extinguishedFires,
                fireList.size(),
                MAX_ACTIVE_FIRES,
                achievement,
                gameOver,
                gameOverReason
        );
    }

    @Override
    public synchronized boolean isGameOver() {
        return gameOver;
    }

    public synchronized int getDefeatedDestroyers() {
        return defeatedDestroyers;
    }

    public synchronized int getExtinguishedFires() {
        return extinguishedFires;
    }

    public synchronized int getAchievement() {
        return achievement;
    }

    public synchronized double getRemainingSeconds() {
        return remainingSeconds;
    }

    @Override
    public synchronized int getActiveFireCount() {
        return fires.size();
    }

    /** Mengambil dan mengosongkan jenis kejadian tertunda secara atomik agar Presenter tidak memicu audio dua kali. */
    @Override
    public synchronized Set<GameEvent> drainEvents() {
        if (pendingEvents.isEmpty()) {
            return Set.of();
        }
        Set<GameEvent> events = EnumSet.copyOf(pendingEvents);
        pendingEvents.clear();
        return events;
    }

    // --- Helper internal simulasi (dipanggil dari blok synchronized) ---

    private void seedGrassPatches() {
        // Satu kesempatan per zona 4x4, lalu isi kekurangannya dari seluruh arena.
        for (int row = 0; row < GRID_ROWS; row += INITIAL_PATCH_REGION_SIZE) {
            for (int col = 0; col < GRID_COLS; col += INITIAL_PATCH_REGION_SIZE) {
                tryPlantGrass(col, row, Math.min(col + INITIAL_PATCH_REGION_SIZE, GRID_COLS),
                        Math.min(row + INITIAL_PATCH_REGION_SIZE, GRID_ROWS));
            }
        }
        while (terrain.getGrassCount() < INITIAL_GRASS_PATCHES && tryPlantGrass(0, 0, GRID_COLS, GRID_ROWS)) {
            // Berhenti bila tidak ada lagi tile yang memenuhi jarak minimum.
        }
    }

    private void updateTerrain(double deltaTime) {
        grassSpawnTimer += deltaTime;
        while (grassSpawnTimer >= GRASS_SPAWN_INTERVAL_SECONDS) {
            grassSpawnTimer -= GRASS_SPAWN_INTERVAL_SECONDS;
            if (terrain.getGrassCount() < MAX_GRASS_PATCHES) {
                tryPlantGrass(0, 0, GRID_COLS, GRID_ROWS);
            }
        }
        terrain.updateRecovery(deltaTime, REGROWING_DURATION_SECONDS);
    }

    private boolean tryPlantGrass(int fromCol, int fromRow, int toCol, int toRow) {
        List<GridPos> candidates = new ArrayList<>();
        for (int row = fromRow; row < toRow; row++) {
            for (int col = fromCol; col < toCol; col++) {
                if (canSpawnGrass(col, row)) {
                    candidates.add(new GridPos(col, row));
                }
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        GridPos selected = candidates.get(random.nextInt(candidates.size()));
        terrain.plant(selected.getCol(), selected.getRow());
        return true;
    }

    // Pisahkan kelayakan layout dan status terrain dari okupansi unit serta proyektil saat ini.
    private boolean canSpawnGrass(int col, int row) {
        if (isMovementBlocked(col, row) || !arenaRules.grassEligible().test(col, row) || !terrain.canPlant(col, row)) {
            return false;
        }
        for (Projectile projectile : projectiles) {
            if (projectile.isActive() && projectile.overlapsTile(col, row)) {
                return false;
            }
        }
        return true;
    }

    private void updateDestroyers(double deltaTime) {
        for (Destroyer d : destroyers) {
            if (!d.isAlive()) {
                continue;
            }
            d.rememberPosition();

            GridPos target = d.getGrassTarget();
            if (target != null && !terrain.isGrass(target.getCol(), target.getRow())) {
                d.releaseTarget();
            }
            if (d.isBurning()) {
                d.updateBurningProgress(deltaTime);
                continue;
            }

            d.updateBurnCooldown(deltaTime);
            moveDestroyer(d, deltaTime);
        }
    }

    // Evaluasi rute hanya saat mencapai pusat petak; jika tidak ada target yang terjangkau, lanjutkan patroli.
    private void moveDestroyer(Destroyer destroyer, double secondsLeft) {
        UnitMovement movement = destroyer.movement();
        while (secondsLeft > 0.0) {
            if (!movement.isBetweenCenters()) {
                GrassTargeting.Route route = findGrassRoute(destroyer);
                if (route == null) {
                    destroyer.releaseTarget();
                    double usedSeconds = advancePatrol(movement, destroyerBunker, secondsLeft);
                    if (usedSeconds == 0.0) {
                        return;
                    }
                    secondsLeft -= usedSeconds;
                    continue;
                }
                destroyer.setGrassTarget(route.target());
                if (route.nextStep() == null) {
                    movement.faceWhileIdle(route.towardPatch());
                    if (destroyer.isBurnCooldownReady(DESTROYER_BURN_COOLDOWN_SECONDS)) {
                        destroyer.startBurning();
                        pendingEvents.add(GameEvent.IGNITION_STARTED);
                    }
                    return;
                }
                movement.startStep(route.nextStep(), 1);
            }
            secondsLeft -= movement.advance(secondsLeft, UNIT_SPEED_TILES_PER_SECOND);
        }
    }

    private GrassTargeting.Route findGrassRoute(Destroyer destroyer) {
        if (terrain.getGrassCount() == 0) {
            return null;
        }
        return GrassTargeting.findRoute(GRID_COLS, GRID_ROWS, destroyer.movement(),
                destroyer.getGrassTarget(), this::isMovementBlocked,
                this::isUnclaimedGrass);
    }

    private boolean isUnclaimedGrass(int col, int row) {
        if (!terrain.isGrass(col, row)) {
            return false;
        }
        for (Destroyer destroyer : destroyers) {
            GridPos target = destroyer.getGrassTarget();
            if (destroyer.isAlive() && target != null && target.getCol() == col && target.getRow() == row) {
                return false;
            }
        }
        return true;
    }

    /** Membuat api hanya untuk Destroyer hidup dengan aksi selesai dan target yang masih berupa rumput. */
    private void completeIgnitions() {
        for (Destroyer destroyer : destroyers) {
            if (!destroyer.isAlive() || !destroyer.isIgnitionReady(DESTROYER_BURN_DURATION_SECONDS)) {
                continue;
            }
            GridPos target = destroyer.getGrassTarget();
            if (target != null && terrain.isGrass(target.getCol(), target.getRow())) {
                igniteGrassAt(target.getCol(), target.getRow());
            }
            destroyer.finishBurning();
        }
    }

    private void updateWarriors(double deltaTime) {
        for (Warrior w : warriors) {
            if (!w.isAlive()) {
                continue;
            }

            double secondsLeft = deltaTime;
            while (true) {
                // Cek sebelum dan sesudah setiap segmen, termasuk saat pusat melintasi batas tile.
                if (terrain.isBurning(w.getCol(), w.getRow())) {
                    w.setAlive(false);
                    pendingEvents.add(GameEvent.WARRIOR_DIED);
                    break;
                }
                if (secondsLeft <= 0.0) {
                    break;
                }
                double usedSeconds = advancePatrol(w.movement(), warriorBunker, secondsLeft);
                if (usedSeconds == 0.0) {
                    break;
                }
                secondsLeft -= usedSeconds;
            }
        }
    }

    /** Menguji lintasan per tick; satu tembakan dapat mengenai satu Destroyer atau satu titik api. */
    private void updateProjectiles(double deltaTime) {
        for (Projectile p : projectiles) {
            if (!p.isActive()) {
                continue;
            }

            double previousX = p.getX();
            double previousY = p.getY();
            double tickFraction = p.updatePosition(deltaTime);

            // Cek tabrakan dengan Destroyer terlebih dahulu
            Destroyer hitDestroyer = findCollidingDestroyer(p, previousX, previousY, tickFraction);
            if (hitDestroyer != null) {
                hitDestroyer.setAlive(false);
                p.setActive(false);
                defeatedDestroyers++;
                pendingEvents.add(GameEvent.DESTROYER_DEFEATED);
                achievement += POINTS_PER_DESTROYER;
                continue;
            }

            // Jika tidak mengenai Destroyer, cek tabrakan dengan titik api
            Fire hitFire = findCollidingFire(p, previousX, previousY);
            if (hitFire != null) {
                hitFire.setActive(false);
                terrain.scorch(hitFire.getCol(), hitFire.getRow(), SCORCHED_DURATION_SECONDS);
                p.setActive(false);
                extinguishedFires++;
                pendingEvents.add(GameEvent.FIRE_EXTINGUISHED);
                achievement += POINTS_PER_FIRE;
                continue;
            }

            // Jika sudah tiba di koordinat klik dan tidak mengenai apa pun, proyektil hilang (meleset)
            if (p.hasReachedTargetCoordinate()) {
                p.setActive(false);
            }
        }
    }

    private void cleanupInactiveEntities() {
        Iterator<Warrior> warriorIt = warriors.iterator();
        while (warriorIt.hasNext()) {
            if (!warriorIt.next().isAlive()) {
                warriorIt.remove();
            }
        }

        Iterator<Destroyer> destroyerIt = destroyers.iterator();
        while (destroyerIt.hasNext()) {
            if (!destroyerIt.next().isAlive()) {
                destroyerIt.remove();
            }
        }

        Iterator<Fire> fireIt = fires.iterator();
        while (fireIt.hasNext()) {
            if (!fireIt.next().isActive()) {
                fireIt.remove();
            }
        }

        Iterator<Projectile> projIt = projectiles.iterator();
        while (projIt.hasNext()) {
            if (!projIt.next().isActive()) {
                projIt.remove();
            }
        }
    }

    private double advancePatrol(UnitMovement movement, Bunker home, double secondsLeft) {
        if (!movement.isBetweenCenters()) {
            int col = movement.getCol();
            int row = movement.getRow();
            Facing direction = movement.getFacing();
            int steps = movement.getPatrolStepsLeft();
            if (steps == 0 || isMovementBlocked(col + direction.colOffset, row + direction.rowOffset)) {
                direction = choosePatrolDirection(movement, home);
                if (direction == null) {
                    movement.idle();
                    return 0.0;
                }
                steps = MIN_PATROL_STEPS + random.nextInt(PATROL_STEP_VARIATIONS);
            }
            movement.startStep(direction, steps);
        }
        return movement.advance(secondsLeft, UNIT_SPEED_TILES_PER_SECOND);
    }

    private Facing choosePatrolDirection(UnitMovement movement, Bunker home) {
        int col = movement.getCol();
        int row = movement.getRow();
        int awayFromHome = home.getCol() == 0 ? 1 : -1;
        boolean nearHome = Math.abs(col - home.getCol()) < HOME_ZONE_COLS;
        Facing previous = movement.getFacing();
        Facing best = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (Facing candidate : PATROL_DIRECTIONS) {
            if (isMovementBlocked(col + candidate.colOffset, row + candidate.rowOffset)) {
                continue;
            }

            double score = random.nextDouble();
            if (nearHome) {
                score += candidate.colOffset * awayFromHome * 1.5;
            }
            if (candidate.colOffset == -previous.colOffset && candidate.rowOffset == -previous.rowOffset) {
                score -= 4.0; // Berbalik hanya jika jalur lain tidak tersedia.
            }
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private void spawnUnitNearBunker(Bunker bunker) {
        if (bunker.getSide() == Bunker.Side.WARRIOR && warriors.size() >= MAX_WARRIORS) {
            return;
        }
        if (bunker.getSide() == Bunker.Side.DESTROYER && destroyers.size() >= MAX_DESTROYERS) {
            return;
        }

        List<int[]> candidates = new ArrayList<>();
        for (int[] dir : CARDINAL_DIRS) {
            int col = bunker.getCol() + dir[0];
            int row = bunker.getRow() + dir[1];
            if (isFreeSpawnTile(col, row)) {
                candidates.add(new int[]{col, row});
            }
        }

        // Jika petak di sisi bunker penuh, cari kandidat valid berjarak Manhattan terdekat.
        if (candidates.isEmpty()) {
            int nearestDistance = Integer.MAX_VALUE;
            for (int r = 0; r < GRID_ROWS; r++) {
                for (int c = 0; c < GRID_COLS; c++) {
                    int distance = Math.abs(c - bunker.getCol()) + Math.abs(r - bunker.getRow());
                    if (distance > nearestDistance || !isFreeSpawnTile(c, r)) {
                        continue;
                    }
                    if (distance < nearestDistance) {
                        candidates.clear();
                        nearestDistance = distance;
                    }
                    candidates.add(new int[]{c, r});
                }
            }
        }

        if (candidates.isEmpty()) {
            return;
        }

        int[] spawnPos = candidates.get(random.nextInt(candidates.size()));
        if (bunker.getSide() == Bunker.Side.WARRIOR) {
            warriors.add(new Warrior(spawnPos[0], spawnPos[1]));
        } else {
            destroyers.add(new Destroyer(spawnPos[0], spawnPos[1]));
        }
    }

    private void igniteGrassAt(int col, int row) {
        terrain.ignite(col, row);
        fires.add(new Fire(col, row));
        // Penyalaan selesai setelah pergerakan, jadi tangani unit yang masih berpijak di tile ini.
        for (Warrior warrior : warriors) {
            if (warrior.isAlive() && warrior.getCol() == col && warrior.getRow() == row) {
                warrior.setAlive(false);
                pendingEvents.add(GameEvent.WARRIOR_DIED);
            }
        }
    }

    private Warrior findNearestAliveWarrior(int targetCol, int targetRow) {
        Warrior nearest = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Warrior w : warriors) {
            if (!w.isAlive()) {
                continue;
            }
            double distSq = w.distanceSquaredTo(targetCol, targetRow);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                nearest = w;
            }
        }
        return nearest;
    }

    private Destroyer findCollidingDestroyer(Projectile p, double previousX, double previousY, double tickFraction) {
        for (Destroyer d : destroyers) {
            if (!d.isAlive()) {
                continue;
            }
            double startX = d.getPreviousX();
            double startY = d.getPreviousY();
            double endX = startX + (d.movement().getX() - startX) * tickFraction;
            double endY = startY + (d.movement().getY() - startY) * tickFraction;
            // Kurangi posisi target pada kedua ujung tick untuk menguji lintasan relatif.
            if (crossesHitRadius(previousX - startX, previousY - startY, p.getX() - endX, p.getY() - endY)) {
                return d;
            }
        }
        return null;
    }

    private Fire findCollidingFire(Projectile p, double previousX, double previousY) {
        for (Fire f : fires) {
            if (!f.isActive()) {
                continue;
            }
            double centerX = f.getCol() + 0.5;
            double centerY = f.getRow() + 0.5;
            if (crossesHitRadius(previousX - centerX, previousY - centerY,
                    p.getX() - centerX, p.getY() - centerY)) {
                return f;
            }
        }
        return null;
    }

    // Proyeksikan titik pusat target (0,0) ke segmen lintasan relatif dan batasi proyeksi pada segmen.
    // Ini mendeteksi tembakan yang melintasi target di antara dua posisi tick.
    private boolean crossesHitRadius(double startX, double startY, double endX, double endY) {
        double dx = endX - startX;
        double dy = endY - startY;
        double lengthSquared = dx * dx + dy * dy;
        double closest = lengthSquared == 0.0 ? 0.0 : -(startX * dx + startY * dy) / lengthSquared;
        closest = Math.max(0.0, Math.min(1.0, closest));
        return Math.hypot(startX + closest * dx, startY + closest * dy) <= PROJECTILE_HIT_RADIUS_TILES;
    }

    private boolean isInsideGrid(int col, int row) {
        return col >= 0 && col < GRID_COLS && row >= 0 && row < GRID_ROWS;
    }

    private boolean isFreeSpawnTile(int col, int row) {
        return !isMovementBlocked(col, row) && !terrain.isBurning(col, row);
    }

    private boolean isBunkerAt(int col, int row) {
        return row == BUNKER_ROW && (col == DESTROYER_BUNKER_COL || col == WARRIOR_BUNKER_COL);
    }

    private boolean isMovementBlocked(int col, int row) {
        // Unit yang bergerak memesan petak asal dan tujuan sampai langkahnya selesai.
        if (!isInsideGrid(col, row) || !playable[row][col]) {
            return true;
        }
        for (Warrior w : warriors) {
            if (w.isAlive() && w.movement().reserves(col, row)) {
                return true;
            }
        }
        for (Destroyer d : destroyers) {
            if (d.isAlive() && d.movement().reserves(col, row)) {
                return true;
            }
        }
        return false;
    }

    // Telusuri semua komponen petak terbuka dengan BFS. Hanya komponen terbesar dipakai untuk gerak dan spawn.
    private boolean[][] findPlayableRegion() {
        boolean[][] visited = new boolean[GRID_ROWS][GRID_COLS];
        List<GridPos> largest = List.of();
        ArrayDeque<GridPos> next = new ArrayDeque<>();
        for (int row = 0; row < GRID_ROWS; row++) {
            for (int col = 0; col < GRID_COLS; col++) {
                enqueueOpenTile(col, row, visited, next);
                if (next.isEmpty()) {
                    continue;
                }
                List<GridPos> component = new ArrayList<>();
                while (!next.isEmpty()) {
                    GridPos cell = next.removeFirst();
                    component.add(cell);
                    for (int[] dir : CARDINAL_DIRS) {
                        enqueueOpenTile(cell.getCol() + dir[0], cell.getRow() + dir[1], visited, next);
                    }
                }
                if (component.size() > largest.size()) {
                    largest = component;
                }
            }
        }
        // Kantong terisolasi di balik penghalang tidak digunakan untuk unit atau target.
        boolean[][] reachable = new boolean[GRID_ROWS][GRID_COLS];
        for (GridPos cell : largest) {
            reachable[cell.getRow()][cell.getCol()] = true;
        }
        return reachable;
    }

    private void enqueueOpenTile(int col, int row, boolean[][] visited, ArrayDeque<GridPos> next) {
        if (isInsideGrid(col, row) && !visited[row][col] && !isBunkerAt(col, row) && !arenaRules.blocked().test(col, row)) {
            visited[row][col] = true;
            next.addLast(new GridPos(col, row));
        }
    }

    // --- Helper package-private untuk pengujian unit simulasi ---

    synchronized void addWarriorForTest(Warrior warrior) {
        warriors.add(warrior);
    }

    synchronized void addDestroyerForTest(Destroyer destroyer) {
        destroyers.add(destroyer);
    }

    synchronized void addFireForTest(Fire fire) {
        int col = fire.getCol();
        int row = fire.getRow();
        if (!terrain.isBurning(col, row)) {
            if (!terrain.isGrass(col, row)) {
                terrain.plant(col, row);
            }
            terrain.ignite(col, row);
            fires.add(fire);
        }
    }

    synchronized void addGrassForTest(int col, int row) {
        if (canSpawnGrass(col, row)) {
            terrain.plant(col, row);
        }
    }

    synchronized void clearUnitsForTest() {
        warriors.clear();
        destroyers.clear();
        fires.clear();
        projectiles.clear();
        terrain.reset();
        pendingEvents.clear();
        grassSpawnTimer = 0.0;
    }
}
