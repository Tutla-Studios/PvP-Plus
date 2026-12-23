package net.tutla.pvpPlus.config;

public enum ConfigSetting {
    HUB_LOCATION("hub_location", SettingType.LOCATION, null),
    RESTORE_INVENTORY("restore_inventory", SettingType.BOOLEAN, true),
    CTML_SCREENS("ctml_screens", SettingType.BOOLEAN, true),
    CTML_QUEUE_FILE("ctml_queue_file", SettingType.CTML_FILE, ""),
    CTML_DUEL_FILE("ctml_duel_file", SettingType.CTML_FILE, ""),
    CTML_KIT_SELECT_FILE("ctml_kit_select_file", SettingType.CTML_FILE, ""),
    CTML_ARENA_SELECT_FILE("ctml_arena_select_file", SettingType.CTML_FILE, ""),
    CTML_HOLOGRAM_FILE("ctml_hologram_file", SettingType.CTML_FILE, "");

    public final String key;
    public final SettingType type;
    /** Value used when config.yml doesn't set this key (null for location settings). */
    public final Object defaultValue;

    ConfigSetting(String key, SettingType type, Object defaultValue) {
        this.key = key;
        this.type = type;
        this.defaultValue = defaultValue;
    }

    public static ConfigSetting fromKey(String key) {
        for (ConfigSetting s : values()) {
            if (s.key.equalsIgnoreCase(key)) return s;
        }
        return null;
    }
}
