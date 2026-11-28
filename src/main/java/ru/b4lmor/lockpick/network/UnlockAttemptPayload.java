package ru.b4lmor.lockpick.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.api.LockpickSuccessEvent;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.config.LockpickConfig;
import ru.b4lmor.lockpick.loot.LockpickLoot;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.profile.LootMode;
import ru.b4lmor.lockpick.skill.LockpickKeys;
import ru.b4lmor.lockpick.skill.LockpickSkill;

import java.util.List;

/**
 * Client -> server: "I solved the lock". The server replays the moves from the lock's start
 * positions and decides success itself; client state is never trusted.
 * Moves are encoded as plate * 2 + (dir > 0 ? 1 : 0).
 */
public record UnlockAttemptPayload(BlockPos pos, List<Integer> moves) implements CustomPacketPayload {
    public static final int MAX_MOVES = 4096;

    public static final Type<UnlockAttemptPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(GothicLockPicking.MODID, "unlock_attempt"));

    public static final StreamCodec<ByteBuf, UnlockAttemptPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, UnlockAttemptPayload::pos,
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(MAX_MOVES)), UnlockAttemptPayload::moves,
        UnlockAttemptPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UnlockAttemptPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            Level level = player.level();
            BlockPos pos = payload.pos();

            if (player.distanceToSqr(Vec3.atCenterOf(pos)) > 64) return;
            if (!level.isLoaded(pos)) return;
            if (!(level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be)) return;

            LockpickProfile base = be.getProfile();
            if (base == null) return;

            // Already unlocked: it is just a chest now. Do not generate loot again and do
            // not show the lock screen, no matter which loot mode the profile had.
            if (be.isUnlocked()) {
                player.openMenu(be);
                return;
            }
            boolean shared = base.mode() == LootMode.SHARED;
            if (!shared && be.hasLooted(player.getUUID())) return;
            if (LockpickKeys.count(player) <= 0) return;

            LockpickProfile profile = base.withRemovedLinks(LockpickConfig.skillRules(LockpickSkill.get(player)).removedLinks());

            int[] state = profile.startPositions();
            for (int move : payload.moves()) {
                int plate = move >> 1;
                int dir = (move & 1) == 1 ? 1 : -1;
                if (plate < 0 || plate >= state.length) return;
                if (!profile.tryMove(state, plate, dir)) return;
            }
            if (!profile.isSolved(state)) return;

            LockpickSuccessEvent event = new LockpickSuccessEvent(player, pos, base, base.rollXp(player.getRandom()));
            NeoForge.EVENT_BUS.post(event);
            if (event.getXp() > 0) player.giveExperiencePoints(event.getXp());

            // Any successful lockpick makes the chest breakable, in both loot modes.
            be.markOpened();
            if (shared) {
                LockpickLoot.openShared(player, be, base);
            } else {
                be.markLooted(player.getUUID());
                LockpickLoot.openPersonal(player, pos, base);
            }
        });
    }
}
