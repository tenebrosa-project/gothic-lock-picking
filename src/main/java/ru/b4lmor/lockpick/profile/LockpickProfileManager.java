package ru.b4lmor.lockpick.profile;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
        loadSaved();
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

    /** Save a profile as a datapack-style JSON under the game's config folder. */
    public static void save(ResourceLocation id, LockpickProfile profile, Path configDir) {
        Path dir = profilesDir(configDir, id.getNamespace());
        try {
            Files.createDirectories(dir);
            Path file = dir.resolve(id.getPath() + ".json");
            Files.writeString(file, profile.toJson().toString(), StandardCharsets.UTF_8);
            CODE.put(id, profile);
            LOGGER.info("Saved lockpick profile {}", id);
        } catch (IOException e) {
            LOGGER.error("Failed to save lockpick profile {}: {}", id, e.toString());
        }
    }

    private static Path profilesDir(Path configDir, String namespace) {
        return configDir.resolve("gothiclockpicking").resolve("data").resolve(namespace).resolve("lockpick_profiles");
    }

    /** Load in-game saved profiles (they are not part of datapacks). */
    private static void loadSaved() {
        Path root = net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("gothiclockpicking").resolve("data");
        if (!Files.isDirectory(root)) return;
        try (var namespaces = Files.list(root)) {
            for (Path namespaceDir : namespaces.toList()) {
                if (!Files.isDirectory(namespaceDir)) continue;
                String namespace = namespaceDir.getFileName().toString();
                Path dir = profilesDir(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get(), namespace);
                if (!Files.isDirectory(dir)) continue;
                try (var files = Files.list(dir)) {
                    for (Path file : files.toList()) {
                        if (!file.getFileName().toString().endsWith(".json")) continue;
                        String name = file.getFileName().toString().replaceFirst("\\.json$", "");
                        ResourceLocation id = ResourceLocation.tryParse(namespace + ":" + name);
                        if (id == null) continue;
                        try {
                            LockpickProfile profile = LockpickProfile.fromJson(
                                JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject());
                            CODE.put(id, profile);
                        } catch (Exception e) {
                            LOGGER.error("Bad saved lockpick profile {}: {}", id, e.toString());
                        }
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.error("Failed to read saved lockpick profiles: {}", e.toString());
        }
    }
}
