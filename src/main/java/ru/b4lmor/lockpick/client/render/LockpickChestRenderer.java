package ru.b4lmor.lockpick.client.render;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.ChestType;

import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;

/**
 * Uses the vanilla chest texture for now.
 * To skin it: add assets/gothiclockpicking/textures/entity/chest/lockpick.png (64x64),
 * an assets/minecraft/atlases/chests.json single source, then point TEXTURE at that id.
 */
public class LockpickChestRenderer extends ChestRenderer<LockpickChestBlockEntity> {

    public static final Material TEXTURE = new Material(Sheets.CHEST_SHEET,
        ResourceLocation.withDefaultNamespace("entity/chest/normal"));

    public LockpickChestRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected Material getMaterial(LockpickChestBlockEntity blockEntity, ChestType chestType) {
        return TEXTURE;
    }
}
