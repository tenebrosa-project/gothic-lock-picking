package ru.b4lmor.lockpick.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.block.LockpickChestBlock;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.config.LockpickConfig;
import ru.b4lmor.lockpick.profile.LockpickProfile;

/**
 * Converts untouched structure chests into locked ones on first right-click, with a
 * config-driven chance. The decision is stable: it depends only on position and world seed.
 */
@EventBusSubscriber(modid = GothicLockPicking.MODID)
public final class DungeonChestConverter {

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isSpectator() || player.isSecondaryUseActive()) return;
        if (!LockpickConfig.dungeonEnabled()) return;

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.CHEST) || state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) return;
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;

        ResourceKey<LootTable> table = chest.getLootTable();
        if (table == null || !LockpickConfig.matchesLootTable(table.location())) return;

        RandomSource random = RandomSource.create(pos.asLong() ^ level.getSeed());
        if (random.nextDouble() >= LockpickConfig.dungeonChance()) return;

        LockpickProfile profile = WorldChestGenerator.profile(level, pos, table.location(), null);

        // Remove the loot table before replacing the block so it cannot drop the contents.
        chest.setLootTable(null);
        level.setBlock(pos, WorldChestGenerator.lockedState(state), Block.UPDATE_ALL);

        if (level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be) {
            be.setInlineProfile(profile);
            LockpickChestBlock.openFor(player, pos, be);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private DungeonChestConverter() {}
}
