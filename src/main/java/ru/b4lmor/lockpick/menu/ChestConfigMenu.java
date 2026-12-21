package ru.b4lmor.lockpick.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.registry.ModRegistry;

import java.util.ArrayList;
import java.util.List;

/**
 * Chest configuration: 27 loot slots plus the player inventory.
 * Loot slots are "ghost" slots: they hold exact copies (count and components) and never
 * consume or hand out real items, so closing or re-editing cannot lose or duplicate anything.
 */
public final class ChestConfigMenu extends AbstractContainerMenu {
    public static final int LOOT_SIZE = 27;
    public static final int REQUIRED_PERMISSION_LEVEL = 2;

    private final BlockPos pos;
    /** Plate layout the editor starts from (client side draft). */
    private final CompoundTag initialProfile;
    private final Container loot;
    /** Client only: slots are hidden while the plate pages are shown. */
    private boolean slotsVisible = true;

    /** Client constructor. */
    public ChestConfigMenu(int windowId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(windowId, inventory, buf.readBlockPos(), buf.readNbt(), new SimpleContainer(LOOT_SIZE));
    }

    public ChestConfigMenu(int windowId, Inventory inventory, BlockPos pos,
                           CompoundTag initialProfile, Container loot) {
        super(ModRegistry.CHEST_CONFIG_MENU.get(), windowId);
        this.pos = pos;
        this.initialProfile = initialProfile;
        this.loot = loot;

        for (int i = 0; i < LOOT_SIZE; i++) addSlot(slot(loot, i, 30 + i % 9 * 18, 36 + i / 9 * 18));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(slot(inventory, 9 + row * 9 + col, 30 + col * 18, 108 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(slot(inventory, col, 30 + col * 18, 166));
    }

    private Slot slot(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y) {
            @Override
            public boolean isActive() {
                return slotsVisible;
            }
        };
    }

    public BlockPos pos() {
        return pos;
    }

    public CompoundTag initialProfile() {
        return initialProfile;
    }

    public void setSlotsVisible(boolean visible) {
        this.slotsVisible = visible;
    }

    /** Editor contents with their slot positions. */
    public List<LockpickProfile.LootEntry> lootEntries() {
        List<LockpickProfile.LootEntry> entries = new ArrayList<>();
        for (int i = 0; i < LOOT_SIZE; i++) {
            ItemStack stack = loot.getItem(i);
            if (!stack.isEmpty()) entries.add(new LockpickProfile.LootEntry(stack.copy(), i));
        }
        return entries;
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId >= 0 && slotId < LOOT_SIZE) {
            clickGhost(slots.get(slotId), button, type, player);
            return;
        }
        // Shift-click in the inventory: copy the stack into the first free loot slot.
        if (type == ClickType.QUICK_MOVE && slotId >= LOOT_SIZE && slotId < slots.size()) {
            ItemStack stack = slots.get(slotId).getItem();
            for (int i = 0; !stack.isEmpty() && i < LOOT_SIZE; i++) {
                if (slots.get(i).hasItem()) continue;
                slots.get(i).set(stack.copy());
                break;
            }
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    /**
     * Left click: put a copy of the carried stack (empty cursor clears).
     * Right click: add one of the carried item (empty cursor removes one).
     * Number keys copy from the hotbar; shift-click and the drop key clear.
     */
    private void clickGhost(Slot slot, int button, ClickType type, Player player) {
        ItemStack carried = getCarried();
        ItemStack current = slot.getItem();
        switch (type) {
            case PICKUP -> {
                if (button == 0) {
                    slot.set(carried.copy());
                } else if (carried.isEmpty()) {
                    if (!current.isEmpty()) slot.set(current.copyWithCount(current.getCount() - 1));
                } else if (ItemStack.isSameItemSameComponents(current, carried)) {
                    int count = Math.min(current.getCount() + 1, current.getMaxStackSize());
                    slot.set(current.copyWithCount(count));
                } else {
                    slot.set(carried.copyWithCount(1));
                }
            }
            case SWAP -> slot.set(player.getInventory().getItem(button).copy());
            case QUICK_MOVE, THROW -> slot.set(ItemStack.EMPTY);
            default -> { }
        }
    }

    /** No drag-splitting into ghost slots. */
    @Override
    public boolean canDragTo(Slot slot) {
        return slot.container != loot;
    }

    /** Double-click must not collect ghost items. */
    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != loot;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.hasPermissions(REQUIRED_PERMISSION_LEVEL)
            && player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
    }
}
