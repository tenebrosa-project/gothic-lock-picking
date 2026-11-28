package ru.b4lmor.lockpick.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

import ru.b4lmor.lockpick.GothicLockPicking;

/**
 * Remappable keys for the lockpicking screen. They show up in the vanilla
 * Controls menu under the mod's own category.
 */
@SuppressWarnings("removal")
@EventBusSubscriber(modid = GothicLockPicking.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LockpickKeys {

    private static final String CATEGORY = "key.categories." + GothicLockPicking.MODID;
    private static String key(String name) {
        return "key." + GothicLockPicking.MODID + "." + name;
    }

    public static final KeyMapping MOVE_LEFT =
        new KeyMapping(key("move_left"), GLFW.GLFW_KEY_LEFT, CATEGORY);
    public static final KeyMapping MOVE_RIGHT =
        new KeyMapping(key("move_right"), GLFW.GLFW_KEY_RIGHT, CATEGORY);
    public static final KeyMapping SELECT_PREV =
        new KeyMapping(key("select_prev"), GLFW.GLFW_KEY_UP, CATEGORY);
    public static final KeyMapping SELECT_NEXT =
        new KeyMapping(key("select_next"), GLFW.GLFW_KEY_DOWN, CATEGORY);
    public static final KeyMapping CONFIRM =
        new KeyMapping(key("confirm"), GLFW.GLFW_KEY_ENTER, CATEGORY);

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(MOVE_LEFT);
        event.register(MOVE_RIGHT);
        event.register(SELECT_PREV);
        event.register(SELECT_NEXT);
        event.register(CONFIRM);
    }

    /**
     * Uses the pretty arrow glyph while a key still has its default value; once the player
     * rebinds it, the real key name is shown instead.
     */
    public static Component label(KeyMapping mapping, int defaultKey, String langKey) {
        return mapping.getKey().getValue() == defaultKey
            ? Component.translatable(langKey)
            : mapping.getTranslatedKeyMessage();
    }

    public static Component pair(KeyMapping first, int firstDefault, String firstLang,
                                 KeyMapping second, int secondDefault, String secondLang) {
        return Component.empty()
            .append(label(first, firstDefault, firstLang))
            .append(" ")
            .append(label(second, secondDefault, secondLang));
    }

    private LockpickKeys() {}
}
