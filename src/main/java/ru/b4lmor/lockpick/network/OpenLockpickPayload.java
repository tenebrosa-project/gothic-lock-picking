package ru.b4lmor.lockpick.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.client.ClientHooks;

/**
 * Server -> client: open the unlock screen. The lock already has skill links removed;
 * the screen also receives the mistake rules. Only the mod's lockpick item is accepted.
 */
public record OpenLockpickPayload(BlockPos pos, CompoundTag profile,
                                  int maxMistakes, boolean resetOnBreak) implements CustomPacketPayload {

    public static final Type<OpenLockpickPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(GothicLockPicking.MODID, "open_lockpick"));

    public static final StreamCodec<ByteBuf, OpenLockpickPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, OpenLockpickPayload::pos,
        ByteBufCodecs.COMPOUND_TAG, OpenLockpickPayload::profile,
        ByteBufCodecs.VAR_INT, OpenLockpickPayload::maxMistakes,
        ByteBufCodecs.BOOL, OpenLockpickPayload::resetOnBreak,
        OpenLockpickPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenLockpickPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> ClientHooks.openLockpick(payload));
    }
}
