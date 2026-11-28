package ru.b4lmor.lockpick.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.registry.ModRegistry;

/** Uses the block renderer for the item so inventory and world textures match. */
public class LockpickChestItemRenderer extends BlockEntityWithoutLevelRenderer {
    private final LockpickChestBlockEntity dummy = new LockpickChestBlockEntity(
        BlockPos.ZERO, ModRegistry.LOCKPICK_CHEST.get().defaultBlockState());

    public LockpickChestItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(dummy, pose, buffer, light, overlay);
    }
}
