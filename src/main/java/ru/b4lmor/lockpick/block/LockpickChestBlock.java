package ru.b4lmor.lockpick.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.config.LockpickConfig;
import ru.b4lmor.lockpick.network.OpenLockpickPayload;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.profile.LootMode;
import ru.b4lmor.lockpick.registry.ModRegistry;
import ru.b4lmor.lockpick.skill.LockpickSkill;

import java.util.function.BiConsumer;

public class LockpickChestBlock extends ChestBlock {

    public LockpickChestBlock(Properties properties) {
        super(properties, () -> ModRegistry.LOCKPICK_CHEST_BE.get());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LockpickChestBlockEntity(pos, state);
    }

    // No double chests: always single.
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(TYPE, ChestType.SINGLE);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be && be.hasProfile()) {
            // An unlocked (shared) chest is an ordinary container: the player takes the loot
            // himself and can close/reopen it as many times as he wants, no lockpicking again.
            if (be.isUnlocked()) return super.useWithoutItem(state, level, pos, player, hit);
            if (player instanceof ServerPlayer sp) openFor(sp, pos, be);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    /** Opens the unlock screen for a player (server side). */
    public static void openFor(ServerPlayer player, BlockPos pos, LockpickChestBlockEntity be) {
        LockpickProfile profile = be.getProfile();
        if (profile == null) {
            player.displayClientMessage(Component.literal("Unknown lockpick profile: " + be.getProfileId()), true);
            return;
        }
        if (profile.mode() == LootMode.PERSONAL && be.hasLooted(player.getUUID())) {
            player.displayClientMessage(
                Component.translatable("message." + GothicLockPicking.MODID + ".already_looted"), true);
            return;
        }
        int skill = LockpickSkill.get(player);
        LockpickConfig.SkillRules rules = LockpickConfig.skillRules(skill);
        LockpickProfile effective = profile.withRemovedLinks(rules.removedLinks());
        PacketDistributor.sendToPlayer(player, new OpenLockpickPayload(
            pos, effective.save(), LockpickConfig.pickItems(), skill, rules.maxMistakes(), rules.resetOnBreak()));
    }

    /** A locked chest cannot be broken by a player, with any tool or in creative. */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
                                       boolean willHarvest, FluidState fluid) {
        if (isLocked(level, pos)) {
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(
                    Component.translatable("message." + GothicLockPicking.MODID + ".chest_locked"), true);
            }
            return false;
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    /** An unlocked lockpick chest drops an ordinary chest with whatever is still inside. */
    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (blockEntity instanceof LockpickChestBlockEntity be && be.hasProfile()) {
            player.awardStat(Stats.BLOCK_MINED.get(this));
            dropChestAndContents(level, pos, be, (stack, at) -> Block.popResource(level, at, stack));
            return;
        }
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return isLocked(level, pos) ? Float.MAX_VALUE : super.getExplosionResistance(state, level, pos, explosion);
    }

    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion,
                                  BiConsumer<ItemStack, BlockPos> dropConsumer) {
        if (level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be && be.hasProfile()) {
            if (!be.isOpened()) return;
            if (!level.isClientSide) dropChestAndContents(level, pos, be, dropConsumer);
            return;
        }
        super.onExplosionHit(state, level, pos, explosion, dropConsumer);
    }

    private static boolean isLocked(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be
            && be.hasProfile() && !be.isOpened();
    }

    private static void dropChestAndContents(Level level, BlockPos pos, LockpickChestBlockEntity be,
                                             BiConsumer<ItemStack, BlockPos> drop) {
        drop.accept(new ItemStack(Items.CHEST), pos);
        for (int i = 0; i < be.getContainerSize(); i++) {
            ItemStack stack = be.getItem(i);
            if (stack.isEmpty()) continue;
            drop.accept(stack.copy(), pos);
            be.setItem(i, ItemStack.EMPTY);
        }
        be.setChanged();
    }
}
