package net.tutla.pvpPlus.config;

public enum ConfigSetting {
    HUB_LOCATION("hub_location", SettingType.LOCATION, null),
    RESTORE_INVENTORY("restore_inventory", SettingType.BOOLEAN, true),
    CTML_SCREENS("ctml_screens", SettingType.BOOLEAN, true),
    CTML_QUEUE_FILE("ctml_queue_file", SettingType.CTML_FILE, ""),
    CTML_DUEL_FILE("ctml_duel_file", SettingType.CTML_FILE, ""),
    CTML_KIT_SELECT_FILE("ctml_kit_select_file", SettingType.CTML_FILE, ""),
    CTML_ARENA_SELECT_FILE("ctml_arena_select_file", SettingType.CTML_FILE, ""),
    CTML_HOLOGRAM_FILE("ctml_hologram_file", SettingType.CTML_FILE, ""),
    CTML_LEADERBOARD_HOLOGRAM_FILE("ctml_leaderboard_hologram_file", SettingType.CTML_FILE, ""),
    CTML_STATS_HOLOGRAM_FILE("ctml_stats_hologram_file", SettingType.CTML_FILE, ""),
    CTML_CUSTOM_QUEUE_FILE("ctml_custom_queue_file", SettingType.CTML_FILE, ""),
    CTML_MY_KITS_FILE("ctml_my_kits_file", SettingType.CTML_FILE, ""),
    CTML_KIT_SETTINGS_FILE("ctml_kit_settings_file", SettingType.CTML_FILE, ""),
    CTML_STATS_FILE("ctml_stats_file", SettingType.CTML_FILE, ""),
    CTML_STATS_KIT_FILE("ctml_stats_kit_file", SettingType.CTML_FILE, ""),
    CTML_LEADERBOARD_FILE("ctml_leaderboard_file", SettingType.CTML_FILE, ""),
    STATS("stats", SettingType.BOOLEAN, false),
    CUSTOM_KITS("custom_kits", SettingType.BOOLEAN, false),
    CUSTOM_KITS_MAX("custom_kits_max", SettingType.NUMBER, 5, 1, 100),
    CUSTOM_KITS_POTION_LEVEL("custom_kits_potion_level", SettingType.NUMBER, 2, 1, 10),
    CUSTOM_KITS_POTION_MINUTES("custom_kits_potion_minutes", SettingType.NUMBER, 8, 1, 60);

    public final String key;
    public final SettingType type;
    /** Value used when config.yml doesn't set this key (null for location settings). */
    public final Object defaultValue;
    public final int min; // only for numbers
    public final int max;

    ConfigSetting(String key, SettingType type, Object defaultValue) {
        this(key, type, defaultValue, 0, 0);
    }

    ConfigSetting(String key, SettingType type, Object defaultValue, int min, int max) {
        this.key = key;
        this.type = type;
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
    }

    public static ConfigSetting fromKey(String key) {
        for (ConfigSetting s : values()) {
            if (s.key.equalsIgnoreCase(key)) return s;
        }
        return null;
    }
}
