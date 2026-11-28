package ru.b4lmor.lockpick.api;

import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import ru.b4lmor.lockpick.profile.LockpickProfile;

/**
 * Posted on the NeoForge event bus on the server after a successful unlock,
 * before loot and XP are granted. Other mods can adjust or replace the XP reward.
 */
@Getter
public class LockpickSuccessEvent extends PlayerEvent {
    private final BlockPos pos;
    private final LockpickProfile profile;
    private int xp;

    public LockpickSuccessEvent(Player player, BlockPos pos, LockpickProfile profile, int xp) {
        super(player);
        this.pos = pos;
        this.profile = profile;
        this.xp = xp;
    }

    /** Vanilla XP the player will receive. */
    public void setXp(int xp) {
        this.xp = Math.max(0, xp);
    }
}
