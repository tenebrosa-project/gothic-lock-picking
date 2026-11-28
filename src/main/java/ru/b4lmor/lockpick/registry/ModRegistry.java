package ru.b4lmor.lockpick.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.block.LockpickChestBlock;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;

public final class ModRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GothicLockPicking.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GothicLockPicking.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GothicLockPicking.MODID);

    public static final DeferredBlock<LockpickChestBlock> LOCKPICK_CHEST = BLOCKS.registerBlock(
        "lockpick_chest", LockpickChestBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST));

    public static final DeferredItem<BlockItem> LOCKPICK_CHEST_ITEM =
        ITEMS.registerSimpleBlockItem("lockpick_chest", LOCKPICK_CHEST);

    /** Lockpick item; included in the gothiclockpicking:lockpicks tag read by the config. */
    public static final DeferredItem<Item> LOCKPICK = ITEMS.registerSimpleItem("lockpick", new Item.Properties());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LockpickChestBlockEntity>> LOCKPICK_CHEST_BE =
        BLOCK_ENTITIES.register("lockpick_chest", () ->
            BlockEntityType.Builder.of(LockpickChestBlockEntity::new, LOCKPICK_CHEST.get()).build(null));

    /** Called from the @Mod constructor. */
    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(ModRegistry::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(LOCKPICK_CHEST_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(LOCKPICK);
        }
    }

    private ModRegistry() {}
}
