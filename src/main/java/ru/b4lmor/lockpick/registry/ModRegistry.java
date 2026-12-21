package ru.b4lmor.lockpick.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.block.LockpickChestBlock;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.menu.ChestConfigMenu;

public final class ModRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GothicLockPicking.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GothicLockPicking.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GothicLockPicking.MODID);

    public static final DeferredBlock<LockpickChestBlock> LOCKPICK_CHEST = BLOCKS.registerBlock(
        "lockpick_chest", LockpickChestBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST));

    public static final DeferredItem<BlockItem> LOCKPICK_CHEST_ITEM =
        ITEMS.registerSimpleBlockItem("lockpick_chest", LOCKPICK_CHEST);

    /** Lockpick items (both work for opening). */
    public static final DeferredItem<Item> LOCKPICK = ITEMS.registerSimpleItem("lockpick", new Item.Properties());
    public static final DeferredItem<Item> LOCKPICK_DEFAULT = ITEMS.registerSimpleItem("lockpick_default", new Item.Properties());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LockpickChestBlockEntity>> LOCKPICK_CHEST_BE =
        BLOCK_ENTITIES.register("lockpick_chest", () ->
            BlockEntityType.Builder.of(LockpickChestBlockEntity::new, LOCKPICK_CHEST.get()).build(null));

    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(Registries.MENU, GothicLockPicking.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<ChestConfigMenu>> CHEST_CONFIG_MENU =
        MENUS.register("chest_config", () -> IMenuTypeExtension.create(ChestConfigMenu::new));

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GothicLockPicking.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATIVE_TAB =
        CREATIVE_TABS.register("general", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + GothicLockPicking.MODID + ".general"))
            .icon(() -> new ItemStack(LOCKPICK.get()))
            .displayItems((features, output) -> {
                output.accept(new ItemStack(LOCKPICK_CHEST_ITEM.get()));
                output.accept(new ItemStack(LOCKPICK.get()));
                output.accept(new ItemStack(LOCKPICK_DEFAULT.get()));
            })
            .build());

    /** Called from the @Mod constructor. */
    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        CREATIVE_TABS.register(modBus);
    }

    private ModRegistry() {}
}
