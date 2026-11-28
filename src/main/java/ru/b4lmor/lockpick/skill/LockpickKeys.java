package ru.b4lmor.lockpick.skill;

import net.minecraft.world.entity.player.Player;

import ru.b4lmor.lockpick.config.LockpickConfig;

/** Server-side access to the player's lockpicks. */
public final class LockpickKeys {

    public static PickMatcher matcher() {
        return PickMatcher.parse(LockpickConfig.pickItems());
    }

    public static int count(Player player) {
        return matcher().count(player);
    }

    /** @return false if the player has no lockpick */
    public static boolean consumeOne(Player player) {
        return matcher().consumeOne(player);
    }

    private LockpickKeys() {}
}
