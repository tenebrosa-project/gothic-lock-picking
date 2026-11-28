package ru.b4lmor.lockpick.api;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.profile.LockpickProfileManager;
import ru.b4lmor.lockpick.skill.LockpickSkill;

import java.util.function.ToIntFunction;

/**
 * Public integration surface for other mods.
 *
 * Profiles can be defined three ways:
 *  1) JSON in any mod's resources: data/&lt;namespace&gt;/lockpick_profiles/&lt;name&gt;.json
 *  2) JSON in a world/server datapack
 *  3) Code via LockpickApi.registerProfile(...)
 * A datapack entry wins when ids collide.
 *
 * LockpickSuccessEvent is posted on the NeoForge event bus before loot and XP are granted.
 */
public final class LockpickApi {

    /** LockpickApi.profile(4).start(2,-1,3,-2).link(0,1,1).build() */
    public static LockpickProfile.Builder profile(int plates) {
        return LockpickProfile.builder(plates);
    }

    /**
     * Register a profile from code. Call once at startup (e.g. FMLCommonSetupEvent
     * with event.enqueueWork). Survives /reload unless a datapack defines the same id.
     */
    public static void registerProfile(ResourceLocation id, LockpickProfile profile) {
        LockpickProfileManager.registerCode(id, profile);
    }

    /** Use a custom skill source (0..2), e.g. RPG stats, instead of the configured scoreboard. */
    public static void setSkillProvider(ToIntFunction<ServerPlayer> provider) {
        LockpickSkill.setProvider(provider);
    }

    @Nullable
    public static LockpickProfile getProfile(ResourceLocation id) {
        return LockpickProfileManager.get(id);
    }

    /** Assign a profile to the lockpick chest at pos. Call on the server. */
    public static boolean lockChest(Level level, BlockPos pos, ResourceLocation profileId) {
        if (LockpickProfileManager.get(profileId) == null) return false;
        if (level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be) {
            be.setProfileId(profileId);
            return true;
        }
        return false;
    }

    private LockpickApi() {}
}
