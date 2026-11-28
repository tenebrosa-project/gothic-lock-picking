package ru.b4lmor.lockpick.skill;

import net.minecraft.world.entity.player.Player;

/** Server-side access to the player's lockpicks. */
public final class LockpickKeys {

    public static int count(Player player) {
        return PickMatcher.count(player);
    }

    /** @return false if the player has no lockpick */
    public static boolean consumeOne(Player player) {
        return PickMatcher.consumeOne(player);
    }

    private LockpickKeys() {}
}
