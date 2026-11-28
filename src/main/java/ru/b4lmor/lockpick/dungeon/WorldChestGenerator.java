package ru.b4lmor.lockpick.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jetbrains.annotations.Nullable;

import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.profile.ProfileGenerator;
import ru.b4lmor.lockpick.registry.ModRegistry;

/**
 * The shared path for a chest that behaves as if it came from a structure: the same
 * position/seed-based randomness, difficulty and loot table handling for both natural
 * conversion and the testing command.
 */
public final class WorldChestGenerator {

    /** Position/seed-based RNG and structure-based difficulty weights, exactly like a world chest. */
    public static LockpickProfile profile(ServerLevel level, BlockPos pos, ResourceLocation lootTable,
                                          @Nullable ProfileGenerator.Difficulty forcedDifficulty) {
        RandomSource random = RandomSource.create(pos.asLong() ^ level.getSeed());
        int[] weights = forcedDifficulty == null ? StructureDifficulty.weights(level, pos) : null;
        return profile(random, lootTable, forcedDifficulty, weights);
    }

    /** @param forcedDifficulty null to roll one from the global config weights */
    public static LockpickProfile profile(RandomSource random, ResourceLocation lootTable,
                                          @Nullable ProfileGenerator.Difficulty forcedDifficulty) {
        return profile(random, lootTable, forcedDifficulty, null);
    }

    private static LockpickProfile profile(RandomSource random, ResourceLocation lootTable,
                                           @Nullable ProfileGenerator.Difficulty forcedDifficulty,
                                           @Nullable int[] weights) {
        ProfileGenerator.Difficulty difficulty = forcedDifficulty != null
            ? forcedDifficulty
            : ProfileGenerator.pickDifficulty(random, weights);
        return ProfileGenerator.generate(difficulty, random, lootTable);
    }

    /** Copy facing/waterlogging from the original chest, but never allow double chests. */
    public static BlockState lockedState(BlockState original) {
        return ModRegistry.LOCKPICK_CHEST.get().defaultBlockState()
            .setValue(ChestBlock.FACING, original.getValue(ChestBlock.FACING))
            .setValue(ChestBlock.WATERLOGGED, original.getValue(ChestBlock.WATERLOGGED))
            .setValue(ChestBlock.TYPE, ChestType.SINGLE);
    }

    private WorldChestGenerator() {}
}
