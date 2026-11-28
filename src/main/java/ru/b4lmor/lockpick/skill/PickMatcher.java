package ru.b4lmor.lockpick.skill;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Matches configured lockpicks: item ids or #tag ids coming from the server config. */
public final class PickMatcher {
    private final List<Item> items = new ArrayList<>();
    private final List<TagKey<Item>> tags = new ArrayList<>();

    public static PickMatcher parse(List<String> entries) {
        PickMatcher matcher = new PickMatcher();
        for (String raw : entries) {
            String text = raw.trim();
            if (text.isEmpty()) continue;
            boolean isTag = text.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(isTag ? text.substring(1) : text);
            if (id == null) continue;
            if (isTag) {
                matcher.tags.add(TagKey.create(Registries.ITEM, id));
            } else {
                Item item = BuiltInRegistries.ITEM.get(id);
                if (item != Items.AIR) matcher.items.add(item);
            }
        }
        return matcher;
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (Item item : items) if (stack.is(item)) return true;
        for (TagKey<Item> tag : tags) if (stack.is(tag)) return true;
        return false;
    }

    public int count(Player player) {
        Inventory inv = player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (matches(stack)) total += stack.getCount();
        }
        return total;
    }

    /** Consume one lockpick. Server-side only. */
    public boolean consumeOne(Player player) {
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

    /** HUD icon: a carried pick, else the first configured item or tagged item. */
    public ItemStack icon(Player player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (matches(stack)) return stack.copyWithCount(1);
        }
        if (!items.isEmpty()) return new ItemStack(items.get(0));
        for (TagKey<Item> tag : tags) {
            Optional<HolderSet.Named<Item>> set = BuiltInRegistries.ITEM.getTag(tag);
            if (set.isPresent()) {
                for (Holder<Item> holder : set.get()) return new ItemStack(holder.value());
            }
        }
        return ItemStack.EMPTY;
    }

    private PickMatcher() {}
}
