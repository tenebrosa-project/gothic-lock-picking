package ru.b4lmor.lockpick.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.config.LockpickConfig;
import ru.b4lmor.lockpick.dungeon.WorldChestGenerator;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.profile.LockpickProfileManager;

import java.util.List;

/** Server side of the in-game chest editor. */
public final class ChestConfigurator {

    /** Whether the block can be configured: a lockpick chest or a single vanilla chest. */
    public static boolean isConfigurable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (level.getBlockEntity(pos) instanceof LockpickChestBlockEntity) return true;
        return state.is(Blocks.CHEST) && state.getValue(ChestBlock.TYPE) == ChestType.SINGLE
            && level.getBlockEntity(pos) instanceof ChestBlockEntity;
    }

    /** Opens the editor. The world is not changed until the player saves. */
    public static void open(ServerPlayer player, BlockPos pos) {
        LockpickProfile base = baseProfile(player.serverLevel(), pos);
        SimpleContainer editor = new SimpleContainer(ChestConfigMenu.LOOT_SIZE);
        fill(editor, base.loot());

        // A chest without a lock filled by hand: start from its real contents, keeping slots.
        if (player.serverLevel().getBlockEntity(pos) instanceof ChestBlockEntity chest
            && !(chest instanceof LockpickChestBlockEntity locked && locked.hasProfile())
            && chest.getLootTable() == null) {
            for (int i = 0; i < chest.getContainerSize() && i < editor.getContainerSize(); i++) {
                editor.setItem(i, chest.getItem(i).copy());
            }
        }

        player.openMenu(new SimpleMenuProvider(
                (windowId, inventory, p) -> new ChestConfigMenu(windowId, inventory, pos, base.save(), editor),
                Component.translatable("screen." + GothicLockPicking.MODID + ".config")),
            buf -> {
                buf.writeBlockPos(pos);
                buf.writeNbt(base.save());
            });
    }

    /** Apply the plate layout and the editor loot to the chest. */
    public static void save(ServerPlayer player, ChestConfigMenu menu, LockpickProfile layout, String name) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = menu.pos();
        if (!level.isLoaded(pos) || !isConfigurable(level, pos)) {
            fail(player, "chest_gone");
            return;
        }
        int minMoves = layout.minMovesToSolve();
        if (minMoves <= 0) {
            fail(player, minMoves < 0 ? "unsolvable" : "already_open");
            return;
        }

        LockpickProfile base = baseProfile(level, pos);
        List<LockpickProfile.LootEntry> loot = menu.lootEntries();
        // Fixed items replace the random loot table; an empty editor keeps the table.
        ResourceLocation table = loot.isEmpty() ? base.lootTable() : null;
        LockpickProfile result = base
            .withLock(layout.startPositions(), layout.links())
            .withLoot(loot, table, table == null ? 1 : base.lootRolls())
            .withMode(layout.mode());

        String profileName = name.trim();
        ResourceLocation profileId = null;
        if (!profileName.isEmpty()) {
            if (!profileName.matches("[a-z0-9_]+")) {
                fail(player, "profile_bad_name");
                return;
            }
            profileId = ResourceLocation.fromNamespaceAndPath(GothicLockPicking.MODID, profileName);
            LockpickProfileManager.save(profileId, result, net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get());
        }

        convertVanillaChest(level, pos);
        if (!(level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be)) return;
        if (profileId == null) be.setInlineProfile(result);
        else be.setProfileId(profileId);
        player.closeContainer();
        player.displayClientMessage(profileId == null
            ? Component.translatable("message." + GothicLockPicking.MODID + ".config_saved", minMoves)
            : Component.translatable("message." + GothicLockPicking.MODID + ".config_saved_profile", profileId, minMoves), false);
    }

    /** Current profile of the chest, or a new default one. */
    private static LockpickProfile baseProfile(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be) {
            LockpickProfile existing = be.getProfile();
            if (existing != null) return existing;
        }
        ResourceLocation table = vanillaLootTable(level, pos);
        return LockpickProfile.builder(3)
            .start(1, -1, 1)
            .mode(LockpickConfig.dungeonMode())
            .lootTable(table)
            .xp(LockpickConfig.xpMin(), LockpickConfig.xpMax())
            .build();
    }

    /** Loot table of a not yet opened structure chest. */
    @Nullable
    private static ResourceLocation vanillaLootTable(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return null;
        ResourceKey<LootTable> key = chest.getLootTable();
        return key == null ? null : key.location();
    }

    private static void convertVanillaChest(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.CHEST) || !(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;
        // Empty it first, otherwise replacing the block would drop the contents.
        chest.setLootTable(null);
        chest.clearContent();
        level.setBlock(pos, WorldChestGenerator.lockedState(state), Block.UPDATE_ALL);
    }

    private static void fill(SimpleContainer container, List<LockpickProfile.LootEntry> loot) {
        // Entries with a slot first, so that slotless ones cannot take their places.
        for (LockpickProfile.LootEntry entry : loot) {
            if (entry.slot() >= 0 && entry.slot() < container.getContainerSize()) {
                container.setItem(entry.slot(), entry.stack().copy());
            }
        }
        for (LockpickProfile.LootEntry entry : loot) {
            if (entry.slot() < 0) container.addItem(entry.stack().copy());
        }
    }

    private static void fail(ServerPlayer player, String key) {
        player.displayClientMessage(
            Component.translatable("message." + GothicLockPicking.MODID + "." + key), false);
    }

    private ChestConfigurator() {}
}
