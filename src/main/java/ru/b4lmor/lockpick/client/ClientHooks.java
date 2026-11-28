package ru.b4lmor.lockpick.client;

import net.minecraft.client.Minecraft;

import ru.b4lmor.lockpick.client.gui.LockpickScreen;
import ru.b4lmor.lockpick.network.OpenLockpickPayload;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.skill.PickMatcher;

/** Client-only helpers; never loaded on a dedicated server. */
public final class ClientHooks {

    public static void openLockpick(OpenLockpickPayload payload) {
        LockpickProfile profile = LockpickProfile.load(payload.profile());
        if (profile == null) return;
        Minecraft.getInstance().setScreen(new LockpickScreen(
            payload.pos(), profile, PickMatcher.parse(payload.pickItems()),
            payload.maxMistakes(), payload.resetOnBreak()));
    }

    private ClientHooks() {}
}
