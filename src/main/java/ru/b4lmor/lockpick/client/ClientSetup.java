package ru.b4lmor.lockpick.client;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.client.gui.ChestConfigScreen;
import ru.b4lmor.lockpick.client.render.LockpickChestItemRenderer;
import ru.b4lmor.lockpick.client.render.LockpickChestRenderer;
import ru.b4lmor.lockpick.client.render.LockpickModels;
import ru.b4lmor.lockpick.registry.ModRegistry;

@EventBusSubscriber(modid = GothicLockPicking.MODID, value = Dist.CLIENT)
public final class ClientSetup {

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(LockpickModels.PLATE);
        event.register(LockpickModels.PIN);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModRegistry.CHEST_CONFIG_MENU.get(), ChestConfigScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistry.LOCKPICK_CHEST_BE.get(), LockpickChestRenderer::new);
    }

    @SubscribeEvent
    public static void registerItemExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new LockpickChestItemRenderer();
                return renderer;
            }
        }, ModRegistry.LOCKPICK_CHEST_ITEM.get());
    }

    private ClientSetup() {}
}
