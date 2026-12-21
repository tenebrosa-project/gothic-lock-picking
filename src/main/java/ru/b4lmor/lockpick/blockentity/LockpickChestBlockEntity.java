package ru.b4lmor.lockpick.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.profile.LockpickProfileManager;
import ru.b4lmor.lockpick.registry.ModRegistry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * NBT layout:
 *   Profile:"ns:name"      id of a datapack profile (assigned by command or NBT)
 *   InlineProfile:{...}    generated or in-game configured profile
 *   InlineLoot:[{Slot,Item}]  fixed loot of the inline profile (kept out of the profile NBT sent to clients)
 *   Looted:[[I;...]]       players who already unlocked it (PERSONAL)
 *   Unlocked:1b            shared chest already unlocked (normal container now)
 *   Opened:1b              lock was solved at least once (chest can be broken)
 * Without a profile it behaves like a normal chest.
 */
public class LockpickChestBlockEntity extends ChestBlockEntity {
    @Nullable
    private ResourceLocation profileId;
    @Nullable
    private LockpickProfile inlineProfile;
    private boolean unlocked = false;
    /** True after any successful unlock, including PERSONAL mode. Controls breakability. */
    private boolean opened = false;
    private final Set<UUID> looted = new HashSet<>();

    public LockpickChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.LOCKPICK_CHEST_BE.get(), pos, state);
    }

    public boolean hasProfile() {
        return inlineProfile != null || profileId != null;
    }

    @Nullable
    public LockpickProfile getProfile() {
        if (inlineProfile != null) return inlineProfile;
        return profileId == null ? null : LockpickProfileManager.get(profileId);
    }

    @Nullable
    public ResourceLocation getProfileId() {
        return profileId;
    }

    /** Assign a profile by id; resets unlock/loot state. */
    public void setProfileId(@Nullable ResourceLocation id) {
        this.profileId = id;
        this.inlineProfile = null;
        resetState();
    }

    /** Assign a generated profile. */
    public void setInlineProfile(LockpickProfile profile) {
        this.inlineProfile = profile;
        this.profileId = null;
        resetState();
    }

    public boolean isUnlocked() {
        return unlocked;
    }

    public void setUnlocked(boolean unlocked) {
        this.unlocked = unlocked;
        if (unlocked) this.opened = true;
        setChanged();
    }

    /** The lock was solved at least once, so the chest may now be broken. */
    public boolean isOpened() {
        return opened;
    }

    public void markOpened() {
        this.opened = true;
        setChanged();
    }

    public boolean hasLooted(UUID player) {
        return looted.contains(player);
    }

    public void markLooted(UUID player) {
        looted.add(player);
        setChanged();
    }

    /** Clear looters, re-lock and clear contents (for SHARED mode). */
    public void resetState() {
        looted.clear();
        unlocked = false;
        opened = false;
        clearContent();
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (profileId != null) tag.putString("Profile", profileId.toString());
        if (inlineProfile != null) {
            tag.put("InlineProfile", inlineProfile.save());
            ListTag items = new ListTag();
            for (LockpickProfile.LootEntry entry : inlineProfile.loot()) {
                if (entry.stack().isEmpty()) continue;
                CompoundTag item = new CompoundTag();
                item.putInt("Slot", entry.slot());
                item.put("Item", entry.stack().save(registries));
                items.add(item);
            }
            tag.put("InlineLoot", items);
        }
        tag.putBoolean("Unlocked", unlocked);
        tag.putBoolean("Opened", opened);
        ListTag list = new ListTag();
        for (UUID id : looted) list.add(NbtUtils.createUUID(id));
        tag.put("Looted", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        profileId = tag.contains("Profile", Tag.TAG_STRING) ? ResourceLocation.tryParse(tag.getString("Profile")) : null;
        inlineProfile = tag.contains("InlineProfile", Tag.TAG_COMPOUND)
            ? LockpickProfile.load(tag.getCompound("InlineProfile")) : null;
        if (inlineProfile != null) {
            List<LockpickProfile.LootEntry> loot = new ArrayList<>();
            for (Tag t : tag.getList("InlineLoot", Tag.TAG_COMPOUND)) {
                CompoundTag item = (CompoundTag) t;
                ItemStack.parse(registries, item.getCompound("Item")).ifPresent(stack ->
                    loot.add(new LockpickProfile.LootEntry(stack, item.getInt("Slot"))));
            }
            inlineProfile = inlineProfile.withLoot(loot, inlineProfile.lootTable(), inlineProfile.lootRolls());
        }
        unlocked = tag.getBoolean("Unlocked");
        opened = unlocked || tag.getBoolean("Opened");
        looted.clear();
        for (Tag t : tag.getList("Looted", Tag.TAG_INT_ARRAY)) looted.add(NbtUtils.loadUUID(t));
    }
}
