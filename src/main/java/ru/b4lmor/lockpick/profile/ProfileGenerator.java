package ru.b4lmor.lockpick.profile;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import ru.b4lmor.lockpick.config.LockpickConfig;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Random locks for structure chests. Links are generated first, then a start state is
 * chosen by BFS from the solved state, so every lock is solvable by construction and has
 * a known minimum number of moves (at least the configured lower bound).
 */
public final class ProfileGenerator {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Keep locks readable: one plate never drives more than two other plates. */
    private static final int MAX_OUTGOING_LINKS = 2;
    /** Avoid locks that are technically valid but tedious to open. */
    private static final int MAX_SLACK = 4;
    private static final int MAX_ATTEMPTS = 48;

    /**
     * Chance (out of 100) of 0, 1 or 2 plates that do not drive any other plate.
     * Easy never gets two: those locks turned out to be too simple.
     */
    private static final int[][] INDEPENDENT_CHANCES = {
        {50, 50},
        {62, 33, 5},
        {64, 33, 3}
    };

    public enum Difficulty { EASY, MEDIUM, HARD }

    /** Uses the global difficulty weights. */
    public static Difficulty pickDifficulty(RandomSource random) {
        return pickDifficulty(random, null);
    }

    /** @param weights optional easy/medium/hard weights overriding the global ones */
    public static Difficulty pickDifficulty(RandomSource random, @Nullable int[] weights) {
        int[] w = weights != null && weights.length == 3 ? weights : LockpickConfig.difficultyWeights();
        int total = w[0] + w[1] + w[2];
        if (total <= 0) return Difficulty.EASY;
        int roll = random.nextInt(total);
        for (int i = 0; i < 3; i++) {
            if (roll < w[i]) return Difficulty.values()[i];
            roll -= w[i];
        }
        return Difficulty.EASY;
    }

    /** @param originalTable loot table of the original chest, used for the improved loot */
    public static LockpickProfile generate(Difficulty difficulty, RandomSource random,
                                           @Nullable ResourceLocation originalTable) {
        int d = difficulty.ordinal();
        int plates = switch (difficulty) {
            case EASY -> 4;
            case MEDIUM -> 5;
            case HARD -> 6;
        };
        int independent = rollIndependent(d, random);
        int minMoves = LockpickConfig.minMoves(d);

        LockpickProfile.Builder chosen = null;
        int[] chosenStart = null;
        int farthestDistance = -1;
        boolean foundInBand = false;

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            LockpickProfile.Builder builder = buildLinks(plates, independent, random);
            builder.start(new int[plates]);
            LockpickProfile solved = builder.build();

            List<int[]> starts = new ArrayList<>();
            int[] farthest = {-1};
            int[] farthestStart = new int[plates];
            solved.forEachReachableState((pos, distance) -> {
                if (distance >= minMoves && distance <= minMoves + MAX_SLACK) {
                    starts.add(pos.clone());
                }
                if (distance > farthest[0]) {
                    farthest[0] = distance;
                    System.arraycopy(pos, 0, farthestStart, 0, plates);
                }
            });

            if (!starts.isEmpty()) {
                chosen = builder;
                chosenStart = starts.get(random.nextInt(starts.size()));
                foundInBand = true;
                break;
            }
            if (farthest[0] > farthestDistance) {
                farthestDistance = farthest[0];
                chosen = builder;
                chosenStart = farthestStart;
            }
        }

        if (chosen == null || chosenStart == null) {
            throw new IllegalStateException("Failed to generate a lockpick profile");
        }
        if (!foundInBand && farthestDistance < minMoves) {
            LOGGER.warn("Could not reach minMoves={} for a {} lock after {} attempts; using {} moves",
                minMoves, difficulty, MAX_ATTEMPTS, farthestDistance);
        }

        chosen.start(chosenStart)
            .mode(LockpickConfig.dungeonMode())
            .lootRolls(rollLootRolls(d, random))
            .luckBonus(LockpickConfig.difficultyLuck(d))
            .xp(LockpickConfig.xpMin() * (d + 1), LockpickConfig.xpMax() * (d + 1));
        if (originalTable != null) chosen.lootTable(originalTable);
        return chosen.build();
    }

    /**
     * Loot is mostly a single roll of the original table: x2 and x3 are rare bonuses
     * rolled once per chest and stored in the profile, so the result stays deterministic.
     */
    private static int rollLootRolls(int difficulty, RandomSource random) {
        int three = LockpickConfig.roll3Chance(difficulty);
        int two = Math.min(LockpickConfig.roll2Chance(difficulty), 100 - three);
        int roll = random.nextInt(100);
        int extra = roll < three ? 2 : roll < three + two ? 1 : 0;
        return LockpickConfig.difficultyRolls(difficulty) + extra;
    }

    /** Number of plates that will not drive any other plate. */
    private static int rollIndependent(int difficulty, RandomSource random) {
        int[] chances = INDEPENDENT_CHANCES[difficulty];
        int roll = random.nextInt(100);
        int acc = 0;
        for (int i = 0; i < chances.length; i++) {
            acc += chances[i];
            if (roll < acc) return i;
        }
        return chances.length - 1;
    }

    /**
     * Every non-independent plate gets exactly one outgoing link, so the number of plates
     * that drive others is fixed by the difficulty roll. Links are random otherwise.
     */
    private static LockpickProfile.Builder buildLinks(int plates, int independent, RandomSource random) {
        LockpickProfile.Builder builder = LockpickProfile.builder(plates);
        List<Integer> order = shuffled(plates, random);
        Set<Integer> free = new HashSet<>(order.subList(0, independent));

        Set<Integer> used = new HashSet<>();
        int[] outgoing = new int[plates];
        for (int from : order) {
            if (free.contains(from) || outgoing[from] >= MAX_OUTGOING_LINKS) continue;
            List<Integer> targets = new ArrayList<>();
            for (int to = 0; to < plates; to++) {
                if (to != from && !used.contains(from * plates + to)) targets.add(to);
            }
            if (targets.isEmpty()) continue;
            int to = targets.get(random.nextInt(targets.size()));
            builder.link(from, to, random.nextBoolean() ? 1 : -1);
            used.add(from * plates + to);
            outgoing[from]++;
        }
        return builder;
    }

    private static List<Integer> shuffled(int plates, RandomSource random) {
        List<Integer> order = new ArrayList<>(plates);
        for (int i = 0; i < plates; i++) order.add(i);
        for (int i = order.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = order.get(i);
            order.set(i, order.get(j));
            order.set(j, tmp);
        }
        return order;
    }

    private ProfileGenerator() {}
}
