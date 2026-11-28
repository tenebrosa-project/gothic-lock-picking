package ru.b4lmor.lockpick.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.skill.LockpickKeys;

/** Client -> server: a failed attempt consumed one lockpick. */
public record LockpickFailPayload(BlockPos pos) implements CustomPacketPayload {

    public static final Type<LockpickFailPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(GothicLockPicking.MODID, "lockpick_fail"));

    public static final StreamCodec<ByteBuf, LockpickFailPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, LockpickFailPayload::pos,
        LockpickFailPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LockpickFailPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            Level level = player.level();
            BlockPos pos = payload.pos();

            if (player.distanceToSqr(Vec3.atCenterOf(pos)) > 64 || !level.isLoaded(pos)) return;
            if (!(level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be)) return;
            if (!be.hasProfile() || be.hasLooted(player.getUUID())) return;

            LockpickKeys.consumeOne(player);
        });
    }
}
