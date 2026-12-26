package com.neonserpent.game;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Owns the Snake simulation, collectibles, milestone rewards and local records. */
public final class SnakeGame {
    public static final int GRID_WIDTH = 28;
    public static final int GRID_HEIGHT = 18;
    private static final long CLIENT_TICK_MILLIS = 50L;
    private static final long COMBO_WINDOW_MILLIS = 4_000L;
    private static final long SPECIAL_FOOD_LIFETIME_MILLIS = 10_000L;
    private static final long REWARD_NOTIFICATION_NANOS = 3_500_000_000L;
    private static final int BOSS_WAVE_SCORE_INTERVAL = 200;
    private static final long BOSS_WARNING_MILLIS = 3_000L;
    private static final long BOSS_WAVE_DURATION_MILLIS = 15_000L;
    private static final long SHIELD_INVULNERABILITY_MILLIS = 1_500L;
    private static final SnakeGame INSTANCE = new SnakeGame();

    private final Random random = new Random();
    private final List<Integer> topScores = new ArrayList<>();
    private final List<ItemStackReward> pendingRewards = new ArrayList<>();
    private final List<SoundCue> pendingSounds = new ArrayList<>();
    // Standard rewards before the player reaches 300 points.
    private static final List<ItemStackReward> REWARD_TABLE = List.of(
        new ItemStackReward(Items.DIAMOND, 5, 10, "5 Diamonds"),
        new ItemStackReward(Items.DIAMOND, 16, 5, "16 Diamonds"),
        new ItemStackReward(Items.DIAMOND_BLOCK, 1, 5, "Diamond Block"),
        new ItemStackReward(Items.DIAMOND_BLOCK, 3, 2, "3 Diamond Blocks"),
        new ItemStackReward(Items.DIAMOND_SWORD, 1, 4, "Diamond Sword"),
        new ItemStackReward(Items.DIAMOND_PICKAXE, 1, 4, "Diamond Pickaxe"),
        new ItemStackReward(Items.DIAMOND_AXE, 1, 2, "Diamond Axe"),
        new ItemStackReward(Items.DIAMOND_HELMET, 1, 2, "Diamond Helmet"),
        new ItemStackReward(Items.DIAMOND_CHESTPLATE, 1, 2, "Diamond Chestplate"),
        new ItemStackReward(Items.DIAMOND_LEGGINGS, 1, 2, "Diamond Leggings"),
        new ItemStackReward(Items.DIAMOND_BOOTS, 1, 2, "Diamond Boots"),
        new ItemStackReward(Items.NETHERITE_SCRAP, 2, 8, "2 Netherite Scrap"),
        new ItemStackReward(Items.ANCIENT_DEBRIS, 2, 6, "2 Ancient Debris"),
        new ItemStackReward(Items.NETHERITE_INGOT, 1, 7, "Netherite Ingot"),
        new ItemStackReward(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1, 4, "Netherite Upgrade"),
        new ItemStackReward(Items.NETHERITE_BLOCK, 1, 1, "Netherite Block"),
        new ItemStackReward(Items.NETHERITE_SWORD, 1, 2, "Netherite Sword"),
        new ItemStackReward(Items.NETHERITE_PICKAXE, 1, 2, "Netherite Pickaxe"),
        new ItemStackReward(Items.NETHERITE_AXE, 1, 1, "Netherite Axe"),
        new ItemStackReward(Items.NETHERITE_HELMET, 1, 1, "Netherite Helmet"),
        new ItemStackReward(Items.NETHERITE_CHESTPLATE, 1, 1, "Netherite Chestplate"),
        new ItemStackReward(Items.NETHERITE_LEGGINGS, 1, 1, "Netherite Leggings"),
        new ItemStackReward(Items.NETHERITE_BOOTS, 1, 1, "Netherite Boots"),
        new ItemStackReward(Items.TOTEM_OF_UNDYING, 1, 5, "Totem of Undying"),
        new ItemStackReward(Items.ELYTRA, 1, 1, "Elytra"),
        new ItemStackReward(Items.BEACON, 1, 3, "Beacon"),
        new ItemStackReward(Items.ENCHANTED_GOLDEN_APPLE, 1, 4, "Enchanted Golden Apple"),
        new ItemStackReward(Items.ENDER_CHEST, 1, 3, "Ender Chest"),
        new ItemStackReward(Items.SHULKER_BOX, 1, 3, "Shulker Box"),
        new ItemStackReward(Items.GOLDEN_CARROT, 8, 1, "8 Golden Carrots"),
        new ItemStackReward(Items.HEART_OF_THE_SEA, 1, 1, "Heart of the Sea"),
        new ItemStackReward(Items.CONDUIT, 1, 1, "Conduit"),
        new ItemStackReward(Items.DRAGON_EGG, 1, 1, "Dragon Egg"),
        new ItemStackReward(Items.TRIDENT, 1, 1, "Trident"),
        new ItemStackReward(Items.MACE, 1, 1, "Mace")
    );

    // Premium-only pool unlocked at 300 points. Every entry is a valuable reward.
    private static final List<ItemStackReward> SUPER_REWARD_TABLE = List.of(
        new ItemStackReward(Items.NETHERITE_SCRAP, 4, 9, "4 Netherite Scrap"),
        new ItemStackReward(Items.ANCIENT_DEBRIS, 4, 7, "4 Ancient Debris"),
        new ItemStackReward(Items.NETHERITE_INGOT, 2, 11, "2 Netherite Ingots"),
        new ItemStackReward(Items.NETHERITE_BLOCK, 2, 5, "2 Netherite Blocks"),
        new ItemStackReward(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1, 7, "Netherite Upgrade"),
        new ItemStackReward(Items.NETHERITE_SWORD, 1, 3, "Netherite Sword"),
        new ItemStackReward(Items.NETHERITE_PICKAXE, 1, 4, "Netherite Pickaxe"),
        new ItemStackReward(Items.NETHERITE_AXE, 1, 2, "Netherite Axe"),
        new ItemStackReward(Items.NETHERITE_HELMET, 1, 2, "Netherite Helmet"),
        new ItemStackReward(Items.NETHERITE_CHESTPLATE, 1, 2, "Netherite Chestplate"),
        new ItemStackReward(Items.NETHERITE_LEGGINGS, 1, 2, "Netherite Leggings"),
        new ItemStackReward(Items.NETHERITE_BOOTS, 1, 2, "Netherite Boots"),
        new ItemStackReward(Items.DIAMOND, 32, 8, "32 Diamonds"),
        new ItemStackReward(Items.DIAMOND_BLOCK, 3, 5, "3 Diamond Blocks"),
        new ItemStackReward(Items.DIAMOND_SWORD, 1, 3, "Diamond Sword"),
        new ItemStackReward(Items.DIAMOND_PICKAXE, 1, 3, "Diamond Pickaxe"),
        new ItemStackReward(Items.DIAMOND_CHESTPLATE, 1, 2, "Diamond Chestplate"),
        new ItemStackReward(Items.DIAMOND_AXE, 1, 2, "Diamond Axe"),
        new ItemStackReward(Items.DIAMOND_HELMET, 1, 1, "Diamond Helmet"),
        new ItemStackReward(Items.DIAMOND_LEGGINGS, 1, 1, "Diamond Leggings"),
        new ItemStackReward(Items.DIAMOND_BOOTS, 1, 2, "Diamond Boots"),
        new ItemStackReward(Items.ELYTRA, 1, 6, "Elytra"),
        new ItemStackReward(Items.TOTEM_OF_UNDYING, 1, 5, "Totem of Undying"),
        new ItemStackReward(Items.ENCHANTED_GOLDEN_APPLE, 1, 2, "Enchanted Golden Apple"),
        new ItemStackReward(Items.MACE, 1, 1, "Mace"),
        new ItemStackReward(Items.DRAGON_EGG, 1, 1, "Dragon Egg"),
        new ItemStackReward(Items.TRIDENT, 1, 1, "Trident"),
        new ItemStackReward(Items.BEACON, 1, 1, "Beacon")
    );

    // A guaranteed rare-roll pool reserved for surviving a Boss Wave.
    private static final List<ItemStackReward> BOSS_REWARD_TABLE = List.of(
        new ItemStackReward(Items.NETHERITE_INGOT, 1, 30, "Netherite Ingot"),
        new ItemStackReward(Items.NETHERITE_BLOCK, 1, 10, "Netherite Block"),
        new ItemStackReward(Items.TOTEM_OF_UNDYING, 1, 20, "Totem of Undying"),
        new ItemStackReward(Items.ENCHANTED_GOLDEN_APPLE, 1, 20, "Enchanted Golden Apple"),
        new ItemStackReward(Items.NETHER_STAR, 1, 15, "Nether Star"),
        new ItemStackReward(Items.ELYTRA, 1, 5, "Elytra")
    );

    private List<Cell> snake = new ArrayList<>();
    private List<Cell> previousSnake = new ArrayList<>();
    private Cell food;
    private Cell hazardBlock;
    private FoodType foodType = FoodType.APPLE;
    private long specialFoodRemainingMillis;
    private boolean shieldActive;
    private int energyCrystalsTowardShield;
    private long shieldInvulnerabilityRemainingMillis;
    private int nextBossWaveScore = BOSS_WAVE_SCORE_INTERVAL;
    private long bossWarningRemainingMillis;
    private long bossWaveRemainingMillis;
    private final List<Integer> queuedBossMilestones = new ArrayList<>();
    private BossType activeBossType = BossType.SWEEPER;
    private int activeBossMilestone;
    private long bossMechanicTimerMillis;
    private boolean bossSweepHorizontal;
    private int bossSweepLane;
    private int bossSweepDirection = 1;
    private boolean bossSweepDangerActive;
    private boolean bossMirrorControlsActive;
    private boolean bossMineDangerActive;
    private final List<Cell> bossWarningCells = new ArrayList<>();
    private final List<Cell> bossDangerCells = new ArrayList<>();
    private final List<Cell> bossMineCenters = new ArrayList<>();
    private GameOverReason gameOverReason = GameOverReason.WALL;
    private Direction direction = Direction.RIGHT;
    private Direction queuedDirection = Direction.RIGHT;
    private Mode mode = Mode.READY;
    private int score;
    private int foodCollected;
    private int recordedSessionScore;
    private int rewardsEarnedThisRun;
    private int totalRelics;
    private long rewardNotificationUntil;
    private long accumulatorMillis;
    private long comboWindowMillis;
    private boolean comboActive;
    private int scorePopupPoints;
    private long scorePopupUntil;
    private String rewardPopupLabel = "";
    private long rewardPopupUntil;
    private SnakeSkin selectedSkin = SnakeSkin.CLASSIC;
    private final Set<SnakeSkin> seenSkinUnlocks = new HashSet<>();

    private SnakeGame() {
        resetRound();
    }

    public static SnakeGame get() {
        return INSTANCE;
    }

    public void loadRecords() {
        Path file = scoreFile();
        if (Files.isRegularFile(file)) {
            topScores.clear();
            try {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    try {
                        int value = Integer.parseInt(line.trim());
                        if (value > 0 && !topScores.contains(value)) {
                            topScores.add(value);
                        }
                    } catch (NumberFormatException ignored) {
                        // Ignore malformed lines without losing other valid scores.
                    }
                }
                sortAndTrimScores();
            } catch (IOException exception) {
                System.err.println("[Neon Serpent] Could not load scores: " + exception.getMessage());
            }
        }
        loadRelics();
        loadSelectedSkin();
        loadSeenSkinUnlocks();
    }

    public void clientTick() {
        if (mode != Mode.RUNNING) {
            return;
        }

        if (shieldInvulnerabilityRemainingMillis > 0L) {
            shieldInvulnerabilityRemainingMillis = Math.max(0L,
                shieldInvulnerabilityRemainingMillis - CLIENT_TICK_MILLIS);
        }

        if (comboWindowMillis > 0L) {
            comboWindowMillis = Math.max(0L, comboWindowMillis - CLIENT_TICK_MILLIS);
            if (comboWindowMillis == 0L) {
                comboActive = false;
            }
        }

        if (specialFoodRemainingMillis > 0L) {
            specialFoodRemainingMillis = Math.max(0L,
                specialFoodRemainingMillis - CLIENT_TICK_MILLIS);
            if (specialFoodRemainingMillis == 0L) {
                // The +40 crystal and its adjacent danger block expire together.
                food = null;
                hazardBlock = null;
                spawnFood();
            }
        }

        tickBossWave();
        if (mode != Mode.RUNNING) {
            return;
        }

        accumulatorMillis += CLIENT_TICK_MILLIS;
        while (accumulatorMillis >= stepMillis() && mode == Mode.RUNNING) {
            accumulatorMillis -= stepMillis();
            moveOneCell();
        }
    }

    public void startOrResume() {
        if (mode == Mode.COMPLETE || mode == Mode.GAME_OVER) {
            return;
        }
        boolean startingNewRun = mode == Mode.READY;
        if (mode == Mode.READY || mode == Mode.PAUSED) {
            if (mode == Mode.READY && food == null) {
                // Collectibles only appear once the player actually starts the run.
                spawnFood();
                if (mode == Mode.COMPLETE) {
                    return;
                }
            }
            previousSnake = new ArrayList<>(snake);
            accumulatorMillis = 0L;
            mode = Mode.RUNNING;
            if (startingNewRun) {
                pendingSounds.add(SoundCue.START);
            }
        }
    }

    public void pause() {
        if (mode == Mode.RUNNING) {
            mode = Mode.PAUSED;
            accumulatorMillis = 0L;
            recordCurrentScore();
        }
    }

    public void newGame() {
        recordCurrentScore();
        resetRound();
        mode = Mode.READY;
    }

    public void queueDirection(Direction next) {
        if (next == null) return;
        if (bossWaveRemainingMillis > 0L && activeBossType == BossType.MIRROR
            && bossMirrorControlsActive) {
            next = switch (next) {
                case LEFT -> Direction.RIGHT;
                case RIGHT -> Direction.LEFT;
                case UP -> Direction.UP;
                case DOWN -> Direction.DOWN;
            };
        }
        if (next == direction || next.isOppositeOf(direction)) return;
        queuedDirection = next;
    }

    private void resetRound() {
        score = 0;
        foodCollected = 0;
        recordedSessionScore = 0;
        rewardsEarnedThisRun = 0;
        rewardNotificationUntil = 0L;
        scorePopupUntil = 0L;
        rewardPopupUntil = 0L;
        scorePopupPoints = 0;
        rewardPopupLabel = "";
        accumulatorMillis = 0L;
        comboWindowMillis = 0L;
        comboActive = false;
        specialFoodRemainingMillis = 0L;
        shieldActive = false;
        energyCrystalsTowardShield = 0;
        shieldInvulnerabilityRemainingMillis = 0L;
        pendingSounds.clear();
        nextBossWaveScore = BOSS_WAVE_SCORE_INTERVAL;
        bossWarningRemainingMillis = 0L;
        bossWaveRemainingMillis = 0L;
        queuedBossMilestones.clear();
        activeBossType = BossType.SWEEPER;
        activeBossMilestone = 0;
        bossMechanicTimerMillis = 0L;
        bossSweepHorizontal = true;
        bossSweepLane = 0;
        bossSweepDirection = 1;
        bossSweepDangerActive = false;
        bossMirrorControlsActive = false;
        bossMineDangerActive = false;
        bossWarningCells.clear();
        bossDangerCells.clear();
        bossMineCenters.clear();
        food = null;
        foodType = FoodType.APPLE;
        hazardBlock = null;
        gameOverReason = GameOverReason.WALL;
        direction = Direction.RIGHT;
        queuedDirection = Direction.RIGHT;

        int centerX = GRID_WIDTH / 2;
        int centerY = GRID_HEIGHT / 2;
        snake = new ArrayList<>(List.of(
            new Cell(centerX, centerY),
            new Cell(centerX - 1, centerY),
            new Cell(centerX - 2, centerY),
            new Cell(centerX - 3, centerY),
            new Cell(centerX - 4, centerY)
        ));
        previousSnake = new ArrayList<>(snake);
        mode = Mode.READY;
        // Leave the field empty on the start screen; food and special items
        // are rolled only after START is pressed.
    }

    private void moveOneCell() {
        direction = queuedDirection;

        Cell head = snake.getFirst();
        Cell nextHead = new Cell(
            head.x() + direction.dx,
            head.y() + direction.dy
        );

        // Hitting the edge ends the run instead of wrapping to the opposite side.
        if (nextHead.x() < 0 || nextHead.x() >= GRID_WIDTH
            || nextHead.y() < 0 || nextHead.y() >= GRID_HEIGHT) {
            endGame(GameOverReason.WALL);
            return;
        }

        if (nextHead.equals(hazardBlock) && !absorbHazard()) {
            endGame(GameOverReason.HAZARD);
            return;
        }

        boolean eating = nextHead.equals(food);
        FoodType collectedType = eating ? foodType : null;
        int oldSegmentsToKeep = eating ? snake.size() : snake.size() - 1;

        // A self-hit costs body blocks, never points. The tail is cut back far
        // enough to leave a valid, non-overlapping snake behind the new head.
        int hitSegment = -1;
        for (int i = 1; i < oldSegmentsToKeep; i++) {
            if (nextHead.equals(snake.get(i))) {
                hitSegment = i;
                break;
            }
        }

        if (hitSegment >= 0) {
            int segmentsToKeep = Math.min(hitSegment, Math.max(1, snake.size() - 2));
            List<Cell> shortened = new ArrayList<>(segmentsToKeep + 1);
            shortened.add(nextHead);
            for (int i = 0; i < segmentsToKeep; i++) {
                shortened.add(snake.get(i));
            }
            snake = shortened;
            // Keep the new shape stable rather than interpolating through the
            // body section that was removed.
            previousSnake = new ArrayList<>(snake);
            pendingSounds.add(SoundCue.TAIL_CUT);
            checkBossHazardCollision();
            if (mode == Mode.RUNNING && eating) {
                collectFood(collectedType);
            }
            return;
        }

        previousSnake = new ArrayList<>(snake);
        List<Cell> moved = new ArrayList<>(snake.size() + (eating ? 1 : 0));
        moved.add(nextHead);
        for (int i = 0; i < oldSegmentsToKeep; i++) {
            moved.add(snake.get(i));
        }
        snake = moved;
        checkBossHazardCollision();
        if (mode != Mode.RUNNING) {
            return;
        }

        if (eating) {
            collectFood(collectedType);
        }
    }

    private void collectFood(FoodType collectedType) {
        // The first food starts the four-second window. Every following
        // food inside that window earns double points and extends the chain.
        comboActive = comboWindowMillis > 0L;
        int multiplier = comboActive ? 2 : 1;
        scorePopupPoints = collectedType.points() * multiplier;
        scorePopupUntil = System.nanoTime() + 1_000_000_000L;
        score += scorePopupPoints;
        foodCollected++;
        comboWindowMillis = COMBO_WINDOW_MILLIS;

        switch (collectedType) {
            case APPLE -> pendingSounds.add(SoundCue.EAT_APPLE);
            case GOLDEN_APPLE -> pendingSounds.add(SoundCue.EAT_GOLDEN);
            case ENERGY_CRYSTAL -> {
                pendingSounds.add(SoundCue.EAT_CRYSTAL);
                energyCrystalsTowardShield++;
                if (energyCrystalsTowardShield >= 2) {
                    energyCrystalsTowardShield = 0;
                    grantShield();
                }
            }
        }

        awardMilestoneRewards();
        checkBossWaveThresholds();
        spawnFood();
    }

    private void awardMilestoneRewards() {
        int reachedMilestones = score / 100;
        if (reachedMilestones <= rewardsEarnedThisRun) {
            return;
        }

        int newlyEarned = reachedMilestones - rewardsEarnedThisRun;
        rewardsEarnedThisRun = reachedMilestones;
        for (int i = 0; i < newlyEarned; i++) {
            ItemStackReward reward = rollReward();
            pendingRewards.add(reward);
            pendingSounds.add(SoundCue.REWARD);
            rewardPopupLabel = reward.label();
            rewardPopupUntil = System.nanoTime() + 2_500_000_000L;
        }
        totalRelics += newlyEarned;
        rewardNotificationUntil = System.nanoTime() + REWARD_NOTIFICATION_NANOS;
        saveRelics();
    }


    private void checkBossWaveThresholds() {
        while (score >= nextBossWaveScore) {
            int milestone = nextBossWaveScore;
            nextBossWaveScore += BOSS_WAVE_SCORE_INTERVAL;
            if (bossWarningRemainingMillis > 0L || bossWaveRemainingMillis > 0L
                || !queuedBossMilestones.isEmpty()) queuedBossMilestones.add(milestone);
            else startBossWarning(milestone);
        }
    }

    private void startBossWarning(int milestone) {
        activeBossMilestone = milestone;
        activeBossType = BossType.forMilestone(milestone);
        pendingSounds.add(SoundCue.BOSS_WARNING);
        bossWarningRemainingMillis = BOSS_WARNING_MILLIS;
        bossWaveRemainingMillis = 0L;
        bossMechanicTimerMillis = 0L;
        bossSweepDangerActive = false;
        bossMirrorControlsActive = false;
        bossMineDangerActive = false;
        bossWarningCells.clear();
        bossDangerCells.clear();
        bossMineCenters.clear();
    }

    private void startBossWave() {
        pendingSounds.add(SoundCue.BOSS_START);
        bossWarningRemainingMillis = 0L;
        bossWaveRemainingMillis = BOSS_WAVE_DURATION_MILLIS;
        bossMechanicTimerMillis = 0L;
        bossSweepDangerActive = false;
        bossMirrorControlsActive = false;
        bossMineDangerActive = false;
        bossWarningCells.clear();
        bossDangerCells.clear();
        bossMineCenters.clear();
        switch (activeBossType) {
            case SWEEPER -> startSweeperPattern();
            case MINEFIELD -> startMinePattern();
            case MIRROR -> {
                bossMirrorControlsActive = true;
                bossMechanicTimerMillis = 2_500L;
            }
        }
    }

    private void tickBossWave() {
        if (bossWarningRemainingMillis > 0L) {
            bossWarningRemainingMillis = Math.max(0L, bossWarningRemainingMillis - CLIENT_TICK_MILLIS);
            if (bossWarningRemainingMillis == 0L) startBossWave();
            return;
        }
        if (bossWaveRemainingMillis <= 0L) return;
        switch (activeBossType) {
            case SWEEPER -> tickSweeperPattern();
            case MINEFIELD -> tickMinePattern();
            case MIRROR -> tickMirrorPattern();
        }
        if (mode != Mode.RUNNING) return;
        bossWaveRemainingMillis = Math.max(0L, bossWaveRemainingMillis - CLIENT_TICK_MILLIS);
        if (bossWaveRemainingMillis == 0L) completeBossWave();
    }

    // Boss 1: a full-width laser sweeps one lane at a time, with a warning first.
    private void startSweeperPattern() {
        bossSweepHorizontal = random.nextBoolean();
        int laneCount = bossSweepHorizontal ? GRID_HEIGHT : GRID_WIDTH;
        bossSweepDirection = random.nextBoolean() ? 1 : -1;
        bossSweepLane = bossSweepDirection > 0 ? 0 : laneCount - 1;
        bossSweepDangerActive = false;
        setSweepLine(bossWarningCells, bossSweepLane);
        bossMechanicTimerMillis = 650L;
    }

    private void tickSweeperPattern() {
        bossMechanicTimerMillis -= CLIENT_TICK_MILLIS;
        if (bossMechanicTimerMillis > 0L) return;
        if (!bossSweepDangerActive) {
            bossWarningCells.clear();
            setSweepLine(bossDangerCells, bossSweepLane);
            bossSweepDangerActive = true;
            bossMechanicTimerMillis = 350L;
            checkBossHazardCollision();
            return;
        }
        bossDangerCells.clear();
        bossSweepDangerActive = false;
        int laneCount = bossSweepHorizontal ? GRID_HEIGHT : GRID_WIDTH;
        bossSweepLane += bossSweepDirection;
        if (bossSweepLane < 0 || bossSweepLane >= laneCount) {
            bossSweepDirection = -bossSweepDirection;
            bossSweepLane += bossSweepDirection * 2;
            bossSweepLane = Math.max(0, Math.min(laneCount - 1, bossSweepLane));
        }
        setSweepLine(bossWarningCells, bossSweepLane);
        bossMechanicTimerMillis = 500L;
    }

    private void setSweepLine(List<Cell> target, int lane) {
        target.clear();
        if (bossSweepHorizontal) {
            for (int x = 0; x < GRID_WIDTH; x++) target.add(new Cell(x, lane));
        } else {
            for (int y = 0; y < GRID_HEIGHT; y++) target.add(new Cell(lane, y));
        }
    }

    // Boss 2: three mines telegraph their locations, then detonate in 3x3 zones.
    private void startMinePattern() {
        bossMineDangerActive = false;
        spawnBossMines();
        bossMechanicTimerMillis = 1_000L;
    }

    private void tickMinePattern() {
        bossMechanicTimerMillis -= CLIENT_TICK_MILLIS;
        if (bossMechanicTimerMillis > 0L) return;
        if (!bossMineDangerActive) {
            bossWarningCells.clear();
            buildMineBlastZones();
            bossMineDangerActive = true;
            bossMechanicTimerMillis = 550L;
            checkBossHazardCollision();
            return;
        }
        bossDangerCells.clear();
        bossMineCenters.clear();
        bossMineDangerActive = false;
        spawnBossMines();
        bossMechanicTimerMillis = 900L;
    }

    private void spawnBossMines() {
        bossWarningCells.clear();
        bossMineCenters.clear();
        bossDangerCells.clear();
        Set<Cell> occupied = new HashSet<>(snake);
        if (food != null) occupied.add(food);
        if (hazardBlock != null) occupied.add(hazardBlock);
        for (int attempt = 0; attempt < 120 && bossMineCenters.size() < 3; attempt++) {
            Cell candidate = new Cell(random.nextInt(GRID_WIDTH), random.nextInt(GRID_HEIGHT));
            if (!occupied.contains(candidate) && !bossMineCenters.contains(candidate)) {
                bossMineCenters.add(candidate);
                bossWarningCells.add(candidate);
                occupied.add(candidate);
            }
        }
    }

    private void buildMineBlastZones() {
        bossDangerCells.clear();
        for (Cell mine : bossMineCenters) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int x = mine.x() + dx;
                    int y = mine.y() + dy;
                    if (x >= 0 && x < GRID_WIDTH && y >= 0 && y < GRID_HEIGHT) {
                        Cell cell = new Cell(x, y);
                        if (!bossDangerCells.contains(cell)) bossDangerCells.add(cell);
                    }
                }
            }
        }
    }

    // Boss 3: a mirror field intermittently swaps left and right for short bursts.
    private void tickMirrorPattern() {
        bossMechanicTimerMillis -= CLIENT_TICK_MILLIS;
        if (bossMechanicTimerMillis > 0L) return;
        bossMirrorControlsActive = !bossMirrorControlsActive;
        bossMechanicTimerMillis = bossMirrorControlsActive ? 2_200L : 1_000L;
    }

    // Boss attacks threaten the head, not every segment of a long tail.
    // This lets the player steer the head clear while the rest of the snake follows.
    private void checkBossHazardCollision() {
        // Boss attacks are head-only. Never test the body or tail against danger cells.
        if (mode != Mode.RUNNING || bossWaveRemainingMillis <= 0L || bossDangerCells.isEmpty()) return;
        Cell head = snake.isEmpty() ? null : snake.get(0);
        if (head != null
            && bossDangerCells.stream().anyMatch(cell -> cell.x() == head.x() && cell.y() == head.y())
            && !absorbHazard()) {
            endGame(GameOverReason.BOSS_HAZARD);
        }
    }

    private void completeBossWave() {
        bossWaveRemainingMillis = 0L;
        bossWarningRemainingMillis = 0L;
        bossMechanicTimerMillis = 0L;
        bossSweepDangerActive = false;
        bossMirrorControlsActive = false;
        bossMineDangerActive = false;
        bossWarningCells.clear();
        bossDangerCells.clear();
        bossMineCenters.clear();
        pendingSounds.add(SoundCue.BOSS_COMPLETE);
        grantShield();
        score += 150;
        scorePopupPoints = 150;
        scorePopupUntil = System.nanoTime() + 1_500_000_000L;
        awardMilestoneRewards();
        ItemStackReward bossReward = rollBossWaveReward();
        pendingRewards.add(bossReward);
        pendingSounds.add(SoundCue.REWARD);
        rewardPopupLabel = activeBossType.displayName() + ": " + bossReward.label();
        rewardPopupUntil = System.nanoTime() + 3_500_000_000L;
        checkBossWaveThresholds();
        if (!queuedBossMilestones.isEmpty() && bossWarningRemainingMillis == 0L) {
            startBossWarning(queuedBossMilestones.removeFirst());
        }
    }

    private ItemStackReward rollBossWaveReward() {
        int roll = random.nextInt(100);
        int cumulative = 0;
        for (ItemStackReward reward : BOSS_REWARD_TABLE) {
            cumulative += reward.chance();
            if (roll < cumulative) {
                return reward;
            }
        }
        return BOSS_REWARD_TABLE.getLast();
    }

    private void endGame(GameOverReason reason) {
        previousSnake = new ArrayList<>(snake);
        accumulatorMillis = 0L;
        comboWindowMillis = 0L;
        comboActive = false;
        specialFoodRemainingMillis = 0L;
        hazardBlock = null;
        bossWarningRemainingMillis = 0L;
        bossWaveRemainingMillis = 0L;
        bossMechanicTimerMillis = 0L;
        queuedBossMilestones.clear();
        bossSweepDangerActive = false;
        bossMirrorControlsActive = false;
        bossMineDangerActive = false;
        bossWarningCells.clear();
        bossDangerCells.clear();
        bossMineCenters.clear();
        gameOverReason = reason;
        mode = Mode.GAME_OVER;
        pendingSounds.add(SoundCue.GAME_OVER);
        recordCurrentScore();
    }

    private void spawnFood() {
        Set<Cell> occupied = new HashSet<>(snake);
        List<Cell> freeCells = new ArrayList<>();
        for (int y = 0; y < GRID_HEIGHT; y++) {
            for (int x = 0; x < GRID_WIDTH; x++) {
                Cell cell = new Cell(x, y);
                if (!occupied.contains(cell)) {
                    freeCells.add(cell);
                }
            }
        }

        food = null;
        hazardBlock = null;
        specialFoodRemainingMillis = 0L;
        if (freeCells.isEmpty()) {
            food = null;
            mode = Mode.COMPLETE;
            recordCurrentScore();
            return;
        }

        int roll = random.nextInt(100);
        int cumulativeChance = 0;
        FoodType selectedType = FoodType.APPLE;
        for (FoodType candidate : FoodType.values()) {
            cumulativeChance += candidate.spawnChance();
            if (roll < cumulativeChance) {
                selectedType = candidate;
                break;
            }
        }

        // A special crystal must always have a free neighbouring hazard cell.
        // If the board is too crowded to place one, this spawn becomes a golden apple.
        List<Cell> spawnCandidates = freeCells;
        if (selectedType == FoodType.ENERGY_CRYSTAL) {
            List<Cell> crystalCandidates = freeCells.stream()
                .filter(cell -> !getFreeAdjacentCells(cell, occupied).isEmpty())
                .toList();
            if (crystalCandidates.isEmpty()) {
                selectedType = FoodType.GOLDEN_APPLE;
            } else {
                spawnCandidates = crystalCandidates;
            }
        }

        food = spawnCandidates.get(random.nextInt(spawnCandidates.size()));
        foodType = selectedType;
        if (foodType == FoodType.ENERGY_CRYSTAL) {
            List<Cell> adjacentCells = getFreeAdjacentCells(food, occupied);
            hazardBlock = adjacentCells.get(random.nextInt(adjacentCells.size()));
            specialFoodRemainingMillis = SPECIAL_FOOD_LIFETIME_MILLIS;
        }
    }

    private List<Cell> getFreeAdjacentCells(Cell cell, Set<Cell> occupied) {
        List<Cell> adjacent = new ArrayList<>(4);
        int[][] offsets = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int[] offset : offsets) {
            int x = cell.x() + offset[0];
            int y = cell.y() + offset[1];
            if (x >= 0 && x < GRID_WIDTH && y >= 0 && y < GRID_HEIGHT) {
                Cell candidate = new Cell(x, y);
                if (!occupied.contains(candidate) && !isAdjacentToHead(candidate)) {
                    adjacent.add(candidate);
                }
            }
        }
        return adjacent;
    }

    private boolean isAdjacentToHead(Cell cell) {
        if (snake.isEmpty()) {
            return false;
        }
        Cell head = snake.getFirst();
        return Math.abs(head.x() - cell.x()) + Math.abs(head.y() - cell.y()) <= 1;
    }

    private void grantShield() {
        if (!shieldActive) {
            shieldActive = true;
            pendingSounds.add(SoundCue.SHIELD_GAIN);
        }
    }

    private boolean absorbHazard() {
        if (shieldInvulnerabilityRemainingMillis > 0L) {
            return true;
        }
        if (!shieldActive) {
            return false;
        }
        shieldActive = false;
        shieldInvulnerabilityRemainingMillis = SHIELD_INVULNERABILITY_MILLIS;
        pendingSounds.add(SoundCue.SHIELD_BREAK);
        return true;
    }

    private long stepMillis() {
        return Math.max(70L, 165L - (foodCollected / 5L) * 8L);
    }

    private void recordCurrentScore() {
        if (score <= 0 || score <= recordedSessionScore) {
            return;
        }

        if (recordedSessionScore > 0) {
            topScores.remove(Integer.valueOf(recordedSessionScore));
        }
        if (!topScores.contains(score)) {
            topScores.add(score);
        }
        recordedSessionScore = score;
        sortAndTrimScores();
        saveRecords();
    }

    private void sortAndTrimScores() {
        topScores.sort(Comparator.reverseOrder());
        while (topScores.size() > 5) {
            topScores.removeLast();
        }
    }

    private void saveRecords() {
        Path file = scoreFile();
        try {
            Files.createDirectories(file.getParent());
            List<String> lines = topScores.stream().map(String::valueOf).toList();
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.err.println("[Neon Serpent] Could not save scores: " + exception.getMessage());
        }
    }

    private void loadRelics() {
        Path file = relicFile();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            totalRelics = Math.max(0, Integer.parseInt(Files.readString(file, StandardCharsets.UTF_8).trim()));
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[Neon Serpent] Could not load relic collection: " + exception.getMessage());
        }
    }

    private void saveRelics() {
        Path file = relicFile();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, Integer.toString(totalRelics), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.err.println("[Neon Serpent] Could not save relic collection: " + exception.getMessage());
        }
    }

    private Path scoreFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("neon-serpent-scores.txt");
    }

    private Path relicFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("neon-serpent-relics.txt");
    }

    /** Interpolation fraction for the currently animated step. */
    public float interpolation(float partialTick) {
        double elapsed = accumulatorMillis
            + Math.max(0.0f, Math.min(1.0f, partialTick)) * CLIENT_TICK_MILLIS;
        return (float) Math.max(0.0, Math.min(1.0, elapsed / stepMillis()));
    }

    public List<Cell> snake() {
        return List.copyOf(snake);
    }

    public List<Cell> previousSnake() {
        return List.copyOf(previousSnake);
    }

    public Cell food() {
        return food;
    }

    public FoodType foodType() {
        return foodType;
    }

    public Cell hazardBlock() {
        return hazardBlock;
    }

    public boolean shieldActive() {
        return shieldActive;
    }

    public boolean shieldInvulnerable() {
        return shieldInvulnerabilityRemainingMillis > 0L;
    }

    public long specialFoodRemainingMillis() {
        return specialFoodRemainingMillis;
    }

    public GameOverReason gameOverReason() {
        return gameOverReason;
    }

    public int score() {
        return score;
    }


    public boolean bossWarningActive() { return bossWarningRemainingMillis > 0L; }
    public int bossWarningSecondsRemaining() {
        return (int) ((bossWarningRemainingMillis + 999L) / 1_000L);
    }
    public boolean bossWaveActive() { return bossWaveRemainingMillis > 0L; }
    public int bossWaveSecondsRemaining() {
        return (int) ((bossWaveRemainingMillis + 999L) / 1_000L);
    }
    public int bossMilestone() { return activeBossMilestone; }
    public BossType bossType() { return activeBossType; }
    public boolean bossMirrorControlsActive() {
        return bossWaveRemainingMillis > 0L && activeBossType == BossType.MIRROR
            && bossMirrorControlsActive;
    }
    public List<Cell> bossWarningCells() { return List.copyOf(bossWarningCells); }
    public List<Cell> bossDangerCells() { return List.copyOf(bossDangerCells); }
    public List<Cell> bossMineCenters() { return List.copyOf(bossMineCenters); }

    public boolean comboActive() {
        return comboActive;
    }

    public int comboMultiplier() {
        return comboActive ? 2 : 1;
    }

    public int bestScore() {
        int stored = topScores.isEmpty() ? 0 : topScores.getFirst();
        return Math.max(stored, score);
    }

    public int foodCollected() {
        return foodCollected;
    }

    public int speedLevel() {
        return 1 + foodCollected / 5;
    }

    public int snakeLength() {
        return snake.size();
    }

    private ItemStackReward rollReward() {
        List<ItemStackReward> table = superOddsActive() ? SUPER_REWARD_TABLE : REWARD_TABLE;
        int roll = random.nextInt(100);
        int cumulative = 0;
        for (ItemStackReward reward : table) {
            cumulative += reward.chance();
            if (roll < cumulative) {
                return reward;
            }
        }
        return table.getLast();
    }

    public List<ItemStackReward> drainPendingRewards() {
        List<ItemStackReward> rewards = List.copyOf(pendingRewards);
        pendingRewards.clear();
        return rewards;
    }

    public List<SoundCue> drainPendingSounds() {
        List<SoundCue> sounds = List.copyOf(pendingSounds);
        pendingSounds.clear();
        return sounds;
    }

    public static boolean isValidReward(Item item, int amount) {
        if (item == null || amount <= 0 || amount > 64) {
            return false;
        }
        return containsReward(REWARD_TABLE, item, amount)
            || containsReward(SUPER_REWARD_TABLE, item, amount)
            || containsReward(BOSS_REWARD_TABLE, item, amount);
    }

    private static boolean containsReward(List<ItemStackReward> table, Item item, int amount) {
        return table.stream().anyMatch(reward -> reward.item() == item && reward.amount() == amount);
    }

    public static List<ItemStackReward> rewardTable() {
        return INSTANCE.superOddsActive() ? SUPER_REWARD_TABLE : REWARD_TABLE;
    }

    public boolean superOddsActive() {
        return score >= 300;
    }

    public int totalRelics() {
        return totalRelics;
    }

    public int pointsToNextRelic() {
        return 100 - (score % 100);
    }

    public boolean rewardNotificationActive() {
        return System.nanoTime() < rewardNotificationUntil;
    }

    public boolean scorePopupActive() { return System.nanoTime() < scorePopupUntil; }
    public int scorePopupPoints() { return scorePopupPoints; }
    public boolean rewardPopupActive() { return System.nanoTime() < rewardPopupUntil; }
    public String rewardPopupLabel() { return rewardPopupLabel; }

    public List<Integer> topScores() {
        return List.copyOf(topScores);
    }

    public SnakeSkin selectedSkin() {
        return selectedSkin;
    }

    public boolean isSkinUnlocked(SnakeSkin skin) {
        return skin != null && bestScore() >= skin.unlockScore();
    }

    public boolean selectSkin(SnakeSkin skin) {
        if (!isSkinUnlocked(skin)) {
            return false;
        }
        selectedSkin = skin;
        saveSelectedSkin();
        return true;
    }

    /** Skins unlocked by BEST but not yet acknowledged in the skins screen. */
    public List<SnakeSkin> newlyUnlockedSkins() {
        return List.of(SnakeSkin.values()).stream()
            .filter(skin -> skin.unlockScore() > 0)
            .filter(this::isSkinUnlocked)
            .filter(skin -> !seenSkinUnlocks.contains(skin))
            .toList();
    }

    public void acknowledgeSkinUnlocks() {
        for (SnakeSkin skin : SnakeSkin.values()) {
            if (skin.unlockScore() > 0 && isSkinUnlocked(skin)) {
                seenSkinUnlocks.add(skin);
            }
        }
        saveSeenSkinUnlocks();
    }

    private void loadSeenSkinUnlocks() {
        Path file = seenSkinsFile();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                try {
                    seenSkinUnlocks.add(SnakeSkin.valueOf(line.trim()));
                } catch (IllegalArgumentException ignored) {
                    // Ignore old or unknown skin names after skin collection updates.
                }
            }
        } catch (IOException exception) {
            System.err.println("[Neon Serpent] Could not load seen skins: " + exception.getMessage());
        }
    }

    private void saveSeenSkinUnlocks() {
        Path file = seenSkinsFile();
        try {
            Files.createDirectories(file.getParent());
            List<String> lines = seenSkinUnlocks.stream().map(Enum::name).toList();
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.err.println("[Neon Serpent] Could not save seen skins: " + exception.getMessage());
        }
    }

    private Path seenSkinsFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("neon-serpent-seen-skins.txt");
    }

    private void loadSelectedSkin() {
        Path file = skinFile();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            SnakeSkin saved = SnakeSkin.valueOf(Files.readString(file, StandardCharsets.UTF_8).trim());
            selectedSkin = isSkinUnlocked(saved) ? saved : SnakeSkin.CLASSIC;
        } catch (IOException | IllegalArgumentException exception) {
            selectedSkin = SnakeSkin.CLASSIC;
            System.err.println("[Neon Serpent] Could not load selected skin: " + exception.getMessage());
        }
    }

    private void saveSelectedSkin() {
        Path file = skinFile();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, selectedSkin.name(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.err.println("[Neon Serpent] Could not save selected skin: " + exception.getMessage());
        }
    }

    private Path skinFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("neon-serpent-skin.txt");
    }

    public Mode mode() {
        return mode;
    }

    public boolean isRunning() {
        return mode == Mode.RUNNING;
    }

    public String statusLabel() {
        return switch (mode) {
            case READY -> "READY TO RUN";
            case RUNNING -> "SYSTEM ONLINE";
            case PAUSED -> "PAUSED";
            case COMPLETE -> "MAX SCORE";
            case GAME_OVER -> "GAME OVER";
        };
    }

    public enum SnakeSkin {
        CLASSIC("CLASSIC NEON", 0),
        COPPER("COPPER CIRCUIT", 50),
        PRISMARINE("TIDAL PRISM", 100),
        CRIMSON("CRIMSON GROVE", 150),
        FROST("GLACIER FLOW", 200),
        QUARTZ("QUARTZ NOVA", 250),
        REDSTONE("REDSTONE PULSE", 300),
        AMETHYST("AMETHYST DREAM", 350),
        EMERALD("EMERALD SENTINEL", 400),
        SCULK("SCULK PHANTOM", 450),
        ENDER("ENDER VOID", 500);

        private final String displayName;
        private final int unlockScore;

        SnakeSkin(String displayName, int unlockScore) {
            this.displayName = displayName;
            this.unlockScore = unlockScore;
        }

        public String displayName() {
            return displayName;
        }

        public int unlockScore() {
            return unlockScore;
        }
    }

    public enum SoundCue {
        START,
        EAT_APPLE,
        EAT_GOLDEN,
        EAT_CRYSTAL,
        TAIL_CUT,
        BOSS_WARNING,
        BOSS_START,
        BOSS_COMPLETE,
        REWARD,
        SHIELD_GAIN,
        SHIELD_BREAK,
        GAME_OVER
    }

    public enum FoodType {
        APPLE(10, 65),
        GOLDEN_APPLE(20, 25),
        ENERGY_CRYSTAL(40, 10);

        private final int points;
        private final int spawnChance;

        FoodType(int points, int spawnChance) {
            this.points = points;
            this.spawnChance = spawnChance;
        }

        public int points() {
            return points;
        }

        public int spawnChance() {
            return spawnChance;
        }
    }

    public record ItemStackReward(Item item, int amount, int chance, String label) {
    }

    public enum Mode {
        READY,
        RUNNING,
        PAUSED,
        COMPLETE,
        GAME_OVER
    }

    public enum GameOverReason {
        WALL,
        HAZARD,
        BOSS_HAZARD
    }

    public enum BossType {
        SWEEPER("THE SWEEPER"),
        MINEFIELD("MINEFIELD"),
        MIRROR("MIRROR MAZE");

        private final String displayName;
        BossType(String displayName) { this.displayName = displayName; }
        public String displayName() { return displayName; }
        public static BossType forMilestone(int milestone) {
            int bossNumber = Math.max(1, milestone / BOSS_WAVE_SCORE_INTERVAL);
            return values()[(bossNumber - 1) % values().length];
        }
    }

    public enum Direction {
        UP(0, -1),
        DOWN(0, 1),
        LEFT(-1, 0),
        RIGHT(1, 0);

        private final int dx;
        private final int dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        public boolean isOppositeOf(Direction other) {
            return dx + other.dx == 0 && dy + other.dy == 0;
        }
    }

    public record Cell(int x, int y) {
    }
}
