package ru.b4lmor.lockpick.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.menu.ChestConfigMenu;
import ru.b4lmor.lockpick.menu.ChestConfigurator;
import ru.b4lmor.lockpick.profile.LockpickProfile;

/**
 * Client -> server: save the chest being edited. Carries plate layout and optional profile name;
 * loot is taken from the server-side menu.
 */
public record SaveChestConfigPayload(int containerId, CompoundTag layout, String profileName) implements CustomPacketPayload {

    public static final Type<SaveChestConfigPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(GothicLockPicking.MODID, "save_chest_config"));

    public static final StreamCodec<ByteBuf, SaveChestConfigPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, SaveChestConfigPayload::containerId,
        ByteBufCodecs.COMPOUND_TAG, SaveChestConfigPayload::layout,
        ByteBufCodecs.STRING_UTF8, SaveChestConfigPayload::profileName,
        SaveChestConfigPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SaveChestConfigPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof ChestConfigMenu menu)) return;
            if (menu.containerId != payload.containerId() || !menu.stillValid(player)) return;
            LockpickProfile layout = LockpickProfile.load(payload.layout());
            if (layout != null) ChestConfigurator.save(player, menu, layout, payload.profileName());
        });
    }
}
