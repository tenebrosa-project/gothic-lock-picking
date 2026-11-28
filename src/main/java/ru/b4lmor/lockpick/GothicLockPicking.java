package ru.b4lmor.lockpick;

import lombok.extern.slf4j.Slf4j;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Slf4j
@Mod(GothicLockPicking.MODID)
public class GothicLockPicking {
    public static final String MODID = "gothiclockpicking";

    public GothicLockPicking(IEventBus modEventBus, ModContainer modContainer) {


        log.info("Gothic Lock Picking mod initialized! modID: {}", MODID);
    }
}
