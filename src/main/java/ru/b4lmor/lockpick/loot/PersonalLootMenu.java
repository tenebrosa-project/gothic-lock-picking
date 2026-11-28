package ru.b4lmor.lockpick.loot;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** Unused items are returned to the player when the personal loot window closes. */
public final class PersonalLootMenu extends ChestMenu {
    private final Container loot;

    public PersonalLootMenu(int windowId, Inventory inventory, Container loot) {
        super(MenuType.GENERIC_9x3, windowId, inventory, loot, 3);
        this.loot = loot;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide) return;
        for (int i = 0; i < loot.getContainerSize(); i++) {
            ItemStack stack = loot.removeItemNoUpdate(i);
            if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack);
        }
    }
}
