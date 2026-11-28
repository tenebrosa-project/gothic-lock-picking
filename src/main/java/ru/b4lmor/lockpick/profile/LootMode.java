package ru.b4lmor.lockpick.profile;

/** How chest loot is shared. Set by the profile's "mode" field. */
public enum LootMode {
    /** Each player gets their own loot; the lock cannot be opened twice by the same player. */
    PERSONAL,
    /** First player to unlock turns it into a normal shared chest. */
    SHARED;

    public static LootMode parse(String value, LootMode fallback) {
        if (value == null) return fallback;
        for (LootMode mode : values()) {
            if (mode.name().equalsIgnoreCase(value.trim())) return mode;
        }
        return fallback;
    }
}
