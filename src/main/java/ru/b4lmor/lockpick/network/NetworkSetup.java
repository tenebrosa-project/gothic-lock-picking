package ru.b4lmor.lockpick.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import ru.b4lmor.lockpick.GothicLockPicking;

@EventBusSubscriber(modid = GothicLockPicking.MODID)
public final class NetworkSetup {

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("3");
        registrar.playToClient(OpenLockpickPayload.TYPE, OpenLockpickPayload.CODEC, OpenLockpickPayload::handle);
        registrar.playToServer(UnlockAttemptPayload.TYPE, UnlockAttemptPayload.CODEC, UnlockAttemptPayload::handle);
        registrar.playToServer(LockpickFailPayload.TYPE, LockpickFailPayload.CODEC, LockpickFailPayload::handle);
        registrar.playToServer(SaveChestConfigPayload.TYPE, SaveChestConfigPayload.CODEC, SaveChestConfigPayload::handle);
    }

    private NetworkSetup() {}
}
