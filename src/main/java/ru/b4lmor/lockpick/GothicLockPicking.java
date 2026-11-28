package ru.b4lmor.lockpick;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

import ru.b4lmor.lockpick.config.LockpickConfig;
import ru.b4lmor.lockpick.registry.ModRegistry;

@Mod(GothicLockPicking.MODID)
public class GothicLockPicking {
    public static final String MODID = "gothiclockpicking";

    public GothicLockPicking(IEventBus modBus, ModContainer container) {
        ModRegistry.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, LockpickConfig.SPEC);
    }
}
