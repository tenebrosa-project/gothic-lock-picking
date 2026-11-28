package ru.b4lmor.lockpick.profile;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import ru.b4lmor.lockpick.GothicLockPicking;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Loads profiles from data/&lt;namespace&gt;/lockpick_profiles/*.json; reloaded by /reload. */
@EventBusSubscriber(modid = GothicLockPicking.MODID)
public final class LockpickProfileManager extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final LockpickProfileManager INSTANCE = new LockpickProfileManager();

    private Map<ResourceLocation, LockpickProfile> profiles = Map.of();
    /** Profiles registered by other mods through LockpickApi. Datapack entries win on id conflicts. */
    private static final Map<ResourceLocation, LockpickProfile> CODE = new ConcurrentHashMap<>();

    private LockpickProfileManager() {
        super(new Gson(), "lockpick_profiles");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, LockpickProfile> result = new HashMap<>();
        files.forEach((id, json) -> {
            try {
                LockpickProfile profile = LockpickProfile.fromJson(json.getAsJsonObject());
                if (!profile.solvable()) LOGGER.warn("Lockpick profile {} is NOT solvable", id);
                result.put(id, profile);
            } catch (Exception e) {
                LOGGER.error("Bad lockpick profile {}: {}", id, e.toString());
            }
        });
        profiles = Map.copyOf(result);
        LOGGER.info("Loaded {} lockpick profiles", profiles.size());
    }

    public static void registerCode(ResourceLocation id, LockpickProfile profile) {
        if (!profile.solvable()) LOGGER.warn("Lockpick profile {} is NOT solvable", id);
        CODE.put(id, profile);
    }

    @Nullable
    public static LockpickProfile get(ResourceLocation id) {
        LockpickProfile fromData = INSTANCE.profiles.get(id);
        return fromData != null ? fromData : CODE.get(id);
    }

    public static Set<ResourceLocation> ids() {
        Set<ResourceLocation> all = new HashSet<>(INSTANCE.profiles.keySet());
        all.addAll(CODE.keySet());
        return all;
    }
}
