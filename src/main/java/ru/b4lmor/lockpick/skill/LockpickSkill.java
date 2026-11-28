package ru.b4lmor.lockpick.skill;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.Scoreboard;
import ru.b4lmor.lockpick.config.LockpickConfig;

import java.util.function.ToIntFunction;

/**
 * Player lockpicking skill: 0, 1 or 2 (Gothic 1 Remake levels).
 * Defaults to the scoreboard objective configured in LockpickConfig; other mods can
 * replace the source through LockpickApi.setSkillProvider.
 */
public final class LockpickSkill {
    public static final int MAX_LEVEL = 2;

    private static volatile ToIntFunction<ServerPlayer> provider = LockpickSkill::fromScoreboard;

    public static void setProvider(ToIntFunction<ServerPlayer> newProvider) {
        provider = newProvider;
    }

    public static int get(ServerPlayer player) {
        return Mth.clamp(provider.applyAsInt(player), 0, MAX_LEVEL);
    }

    private static int fromScoreboard(ServerPlayer player) {
        Scoreboard scoreboard = player.getScoreboard();
        Objective objective = scoreboard.getObjective(LockpickConfig.skillObjective());
        if (objective == null) return 0;
        ReadOnlyScoreInfo info = scoreboard.getPlayerScoreInfo(player, objective);
        return info == null ? 0 : info.value();
    }

    private LockpickSkill() {}
}
