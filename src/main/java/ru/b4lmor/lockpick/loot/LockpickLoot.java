package ru.b4lmor.lockpick.loot;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.profile.LockpickProfile;

import java.util.ArrayList;
import java.util.List;

/** Generates profile loot and grants it through a personal window or a shared chest. */
public final class LockpickLoot {

    /** Fixed entries plus random loot table rolls, accounting for lootRolls and luckBonus. */
    public static SimpleContainer generate(ServerPlayer player, BlockPos pos, LockpickProfile profile) {
        ServerLevel level = player.serverLevel();
        SimpleContainer loot = new SimpleContainer(27);

        List<ItemStack> auto = new ArrayList<>();
        for (LockpickProfile.LootEntry entry : profile.loot()) {
            int slot = entry.slot();
            if (slot >= 0 && slot < loot.getContainerSize() && loot.getItem(slot).isEmpty()) {
                loot.setItem(slot, entry.stack().copy());
            } else {
                auto.add(entry.stack().copy());
            }
        }
        for (ItemStack stack : auto) loot.addItem(stack);

        ResourceLocation tableId = profile.lootTable();
        if (tableId != null) {
            LootTable table = level.getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, tableId));
            LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withOptionalParameter(LootContextParams.THIS_ENTITY, player)
                .withLuck(player.getLuck() + profile.luckBonus())
                .create(LootContextParamSets.CHEST);
            table.fill(loot, params, level.random.nextLong());
            for (int roll = 1; roll < profile.lootRolls(); roll++) {
                table.getRandomItems(params, level.random.nextLong(), loot::addItem);
            }
        }
        return loot;
    }

    /** PERSONAL: dedicated container that drops leftovers into the player's inventory on close. */
    public static void openPersonal(ServerPlayer player, BlockPos pos, LockpickProfile profile) {
        SimpleContainer loot = generate(player, pos, profile);
        player.openMenu(new SimpleMenuProvider(
            (windowId, inventory, p) -> new PersonalLootMenu(windowId, inventory, loot),
            Component.translatable("container.chest")));
    }

    /**
     * SHARED: put loot into the real chest and open it. Nothing is moved into the player's
     * inventory automatically: the player takes the items himself and may close and reopen
     * the chest freely, since it stays unlocked on the server.
     */
    public static void openShared(ServerPlayer player, LockpickChestBlockEntity be, LockpickProfile profile) {
        SimpleContainer loot = generate(player, be.getBlockPos(), profile);
        for (int i = 0; i < loot.getContainerSize(); i++) {
            ItemStack stack = loot.getItem(i);
            if (stack.isEmpty()) continue;
            int slot = i < be.getContainerSize() && be.getItem(i).isEmpty() ? i : firstFreeSlot(be);
            if (slot >= 0) be.setItem(slot, stack.copy());
        }
        be.setUnlocked(true);
        be.setChanged();
        player.openMenu(be);
    }

    private static int firstFreeSlot(LockpickChestBlockEntity be) {
        for (int i = 0; i < be.getContainerSize(); i++) {
            if (be.getItem(i).isEmpty()) return i;
        }
        return -1;
    }

    private LockpickLoot() {}
}
