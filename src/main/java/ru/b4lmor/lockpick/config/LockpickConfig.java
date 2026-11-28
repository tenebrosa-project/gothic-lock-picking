package ru.b4lmor.lockpick.config;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
import ru.b4lmor.lockpick.profile.LootMode;

import java.util.Arrays;
import java.util.List;

/**
 * config/gothiclockpicking-common.toml. Server-side only: everything the screen needs
 * is sent to the client when the lock screen opens.
 */
public final class LockpickConfig {
    public static final ModConfigSpec SPEC;

    /** Unlock rules for skill levels 0, 1, 2 (modeled after Gothic 1 Remake). */
    public record SkillRules(int maxMistakes, int removedLinks, boolean resetOnBreak) {}

    private static final ModConfigSpec.ConfigValue<String> PICK_ITEMS;
    private static final ModConfigSpec.ConfigValue<String> SKILL_OBJECTIVE;
    private static final ModConfigSpec.IntValue[] MISTAKES = new ModConfigSpec.IntValue[3];
    private static final ModConfigSpec.IntValue[] REMOVED_LINKS = new ModConfigSpec.IntValue[3];
    private static final ModConfigSpec.BooleanValue[] RESET_ON_BREAK = new ModConfigSpec.BooleanValue[3];

    private static final ModConfigSpec.BooleanValue DUNGEON_ENABLED;
    private static final ModConfigSpec.DoubleValue DUNGEON_CHANCE;
    private static final ModConfigSpec.EnumValue<LootMode> DUNGEON_MODE;
    private static final ModConfigSpec.ConfigValue<String> DUNGEON_TABLES;
    private static final ModConfigSpec.IntValue XP_MIN;
    private static final ModConfigSpec.IntValue XP_MAX;
    private static final ModConfigSpec.IntValue[] D_WEIGHT = new ModConfigSpec.IntValue[3];
    private static final ModConfigSpec.IntValue[] D_ROLLS = new ModConfigSpec.IntValue[3];
    private static final ModConfigSpec.IntValue[] D_ROLL2_CHANCE = new ModConfigSpec.IntValue[3];
    private static final ModConfigSpec.IntValue[] D_ROLL3_CHANCE = new ModConfigSpec.IntValue[3];
    private static final ModConfigSpec.DoubleValue[] D_LUCK = new ModConfigSpec.DoubleValue[3];
    private static final ModConfigSpec.IntValue[] D_MIN_MOVES = new ModConfigSpec.IntValue[3];
    private static final ModConfigSpec.BooleanValue LOCATION_DIFFICULTY;
    private static final ModConfigSpec.ConfigValue<String> LOCATION_EASY;
    private static final ModConfigSpec.ConfigValue<String> LOCATION_MEDIUM;
    private static final ModConfigSpec.ConfigValue<String> LOCATION_HARD;
    private static final ModConfigSpec.ConfigValue<String>[] LOCATION_WEIGHTS = new ModConfigSpec.ConfigValue[3];
    private static final ModConfigSpec.BooleanValue TEST_CHEST_COMMAND;
    private static final ModConfigSpec.ConfigValue<String> TEST_CHEST_TABLE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        PICK_ITEMS = b
            .comment("Items that count as lockpicks: comma-separated item ids or #tags.",
                "Default is the tag defined by this mod; add your own items to that tag from a datapack",
                "or list them here, e.g. \"#gothiclockpicking:lockpicks, mymod:key_simple\"")
            .define("lockpickItems", "#gothiclockpicking:lockpicks");

        b.comment("Lockpicking skill levels 0, 1, 2 (modeled after Gothic 1 Remake)").push("skill");
        SKILL_OBJECTIVE = b
            .comment("Scoreboard objective that holds the player's skill (0, 1 or 2)")
            .define("objective", "stat_lockpicking");
        int[] mistakes = {1, 2, 3};
        int[] removed = {0, 1, 2};
        boolean[] reset = {true, false, false};
        for (int i = 0; i < 3; i++) {
            b.push("level" + i);
            MISTAKES[i] = b.comment("Mistakes (a plate hits the wall or a wrong Enter) before a pick breaks")
                .defineInRange("mistakes", mistakes[i], 1, 50);
            REMOVED_LINKS[i] = b.comment("How many links between plates are removed from every lock")
                .defineInRange("removedLinks", removed[i], 0, 8);
            RESET_ON_BREAK[i] = b.comment("Whether a broken pick resets all plates to their start positions")
                .define("resetOnBreak", reset[i]);
            b.pop();
        }
        b.pop();

        b.comment("Replace vanilla structure chests (dungeons, villages, ...) with locked ones").push("dungeon");
        DUNGEON_ENABLED = b.define("enabled", true);
        DUNGEON_CHANCE = b.comment("Chance (0..1) that an untouched structure chest turns out to be locked")
            .defineInRange("chance", 0.66, 0.0, 1.0);
        DUNGEON_MODE = b.comment("SHARED (default): first to open unlocks a normal chest for everyone; PERSONAL: separate loot for each player")
            .defineEnum("mode", LootMode.SHARED);
        DUNGEON_TABLES = b.comment("Comma-separated loot table id prefixes of chests that may become locked")
            .define("lootTablePrefixes", "minecraft:chests/");
        XP_MIN = b.comment("XP reward range for generated chests; multiplied by 1/2/3 for easy/medium/hard")
            .defineInRange("xpMin", 5, 0, 10000);
        XP_MAX = b.defineInRange("xpMax", 15, 0, 10000);
        String[] names = {"easy", "medium", "hard"};
        int[] weight = {60, 30, 10};
        int[] rolls = {1, 1, 1};
        int[] roll2 = {15, 20, 20};
        int[] roll3 = {1, 3, 3};
        double[] luck = {0.0, 1.0, 2.0};
        int[] minMoves = {5, 8, 11};
        for (int i = 0; i < 3; i++) {
            b.push(names[i]);
            D_WEIGHT[i] = b.comment("Relative chance of this difficulty").defineInRange("weight", weight[i], 0, 1000);
            D_ROLLS[i] = b.comment("Base number of loot table rolls (x1)")
                .defineInRange("rolls", rolls[i], 1, 10);
            D_ROLL2_CHANCE[i] = b.comment("Percent chance of one extra roll (x2)")
                .defineInRange("roll2Chance", roll2[i], 0, 100);
            D_ROLL3_CHANCE[i] = b.comment("Percent chance of two extra rolls (x3)")
                .defineInRange("roll3Chance", roll3[i], 0, 100);
            D_LUCK[i] = b.comment("Extra luck added to the loot table roll")
                .defineInRange("luckBonus", luck[i], 0.0, 10.0);
            D_MIN_MOVES[i] = b.comment("Minimum number of moves needed to solve a generated lock (lower bound)")
                .defineInRange("minMoves", minMoves[i], 1, 32);
            b.pop();
        }

        b.comment("Bias difficulty weights by the structure the chest is in instead of forcing a tier")
            .push("location");
        LOCATION_DIFFICULTY = b.define("enabled", true);
        LOCATION_EASY = b.comment("Structure ids or #tags whose chests use easyWeights (e.g. #minecraft:village)")
            .define("easyStructures", "#minecraft:village");
        LOCATION_MEDIUM = b.comment("Structure ids or #tags whose chests use mediumWeights")
            .define("mediumStructures", "minecraft:desert_pyramid,minecraft:jungle_pyramid,minecraft:mineshaft,"
                + "minecraft:mineshaft_mesa,minecraft:swamp_hut,minecraft:trail_ruins");
        LOCATION_HARD = b.comment("Structure ids or #tags whose chests use hardWeights")
            .define("hardStructures", "minecraft:ancient_city,minecraft:stronghold,minecraft:mansion,"
                + "minecraft:end_city,minecraft:trial_chambers,minecraft:monument,minecraft:fortress,"
                + "minecraft:bastion_remnant");
        LOCATION_WEIGHTS[0] = b.comment("Difficulty weights (easy,medium,hard) used in easyStructures")
            .define("easyWeights", "80,15,5");
        LOCATION_WEIGHTS[1] = b.comment("Difficulty weights (easy,medium,hard) used in mediumStructures")
            .define("mediumWeights", "20,60,20");
        LOCATION_WEIGHTS[2] = b.comment("Difficulty weights (easy,medium,hard) used in hardStructures")
            .define("hardWeights", "5,15,80");
        b.pop();
        b.pop();

        b.comment("Helpers for testing without hunting for structure chests").push("debug");
        TEST_CHEST_COMMAND = b
            .comment("Enable /lockpick spawn, which places a generated locked chest in front of you")
            .define("testChestCommand", true);
        TEST_CHEST_TABLE = b
            .comment("Loot table used by /lockpick spawn when no table is given")
            .define("testChestLootTable", "minecraft:chests/simple_dungeon");
        b.pop();

        SPEC = b.build();
    }

    public static List<String> pickItems() {
        return Arrays.stream(PICK_ITEMS.get().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public static String skillObjective() {
        return SKILL_OBJECTIVE.get();
    }

    public static SkillRules skillRules(int skill) {
        int i = Math.max(0, Math.min(2, skill));
        return new SkillRules(MISTAKES[i].get(), REMOVED_LINKS[i].get(), RESET_ON_BREAK[i].get());
    }

    public static boolean dungeonEnabled() {
        return DUNGEON_ENABLED.get();
    }

    public static double dungeonChance() {
        return DUNGEON_CHANCE.get();
    }

    public static LootMode dungeonMode() {
        return DUNGEON_MODE.get();
    }

    public static boolean matchesLootTable(ResourceLocation id) {
        String text = id.toString();
        for (String prefix : DUNGEON_TABLES.get().split(",")) {
            String p = prefix.trim();
            if (!p.isEmpty() && text.startsWith(p)) return true;
        }
        return false;
    }

    public static int xpMin() {
        return XP_MIN.get();
    }

    public static int xpMax() {
        return XP_MAX.get();
    }

    public static int difficultyWeight(int i) {
        return D_WEIGHT[i].get();
    }

    public static int[] difficultyWeights() {
        return new int[] {difficultyWeight(0), difficultyWeight(1), difficultyWeight(2)};
    }

    public static int difficultyRolls(int i) {
        return D_ROLLS[i].get();
    }

    public static int roll2Chance(int i) {
        return D_ROLL2_CHANCE[i].get();
    }

    public static int roll3Chance(int i) {
        return D_ROLL3_CHANCE[i].get();
    }

    public static float difficultyLuck(int i) {
        return D_LUCK[i].get().floatValue();
    }

    public static int minMoves(int i) {
        return D_MIN_MOVES[i].get();
    }

    public static boolean locationDifficulty() {
        return LOCATION_DIFFICULTY.get();
    }

    public static List<String> locationStructures(int tier) {
        return Arrays.stream(locationStructuresValue(tier).split(","))
            .map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    /** Difficulty weights (easy, medium, hard) for a structure tier; falls back to the global weights. */
    public static int[] locationWeights(int tier) {
        String[] parts = locationWeightsValue(tier).split(",");
        if (parts.length != 3) return difficultyWeights();
        int[] result = new int[3];
        try {
            for (int i = 0; i < 3; i++) result[i] = Math.max(0, Integer.parseInt(parts[i].trim()));
        } catch (NumberFormatException e) {
            return difficultyWeights();
        }
        return result;
    }

    private static String locationStructuresValue(int tier) {
        return switch (tier) {
            case 0 -> LOCATION_EASY.get();
            case 1 -> LOCATION_MEDIUM.get();
            case 2 -> LOCATION_HARD.get();
            default -> throw new IllegalArgumentException("tier must be 0..2");
        };
    }

    private static String locationWeightsValue(int tier) {
        return switch (tier) {
            case 0 -> LOCATION_WEIGHTS[0].get();
            case 1 -> LOCATION_WEIGHTS[1].get();
            case 2 -> LOCATION_WEIGHTS[2].get();
            default -> throw new IllegalArgumentException("tier must be 0..2");
        };
    }

    public static boolean testChestCommand() {
        return TEST_CHEST_COMMAND.get();
    }

    public static String testChestLootTable() {
        return TEST_CHEST_TABLE.get();
    }

    private LockpickConfig() {}
}
