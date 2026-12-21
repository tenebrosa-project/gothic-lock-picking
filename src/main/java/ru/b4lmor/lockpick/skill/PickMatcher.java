package ru.b4lmor.lockpick.skill;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import ru.b4lmor.lockpick.registry.ModRegistry;

/** Mod lockpick items. Both variants work. */
public final class PickMatcher {

    public static boolean matches(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(ModRegistry.LOCKPICK.get()) || stack.is(ModRegistry.LOCKPICK_DEFAULT.get()));
    }

    public static int count(Player player) {
        Inventory inv = player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (matches(stack)) total += stack.getCount();
        }
        return total;
    }

    /** Consume one lockpick. Server-side only. */
    public static boolean consumeOne(Player player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (matches(stack)) {
                stack.shrink(1);
                inv.setChanged();
                return true;
            }
        }
        return false;
    }

    /** HUD icon: a carried pick, or the default lockpick icon when none is carried. */
    public static ItemStack icon(Player player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (matches(stack)) return stack.copyWithCount(1);
        }
        return new ItemStack(ModRegistry.LOCKPICK_DEFAULT.get());
    }

    private PickMatcher() {}
}
