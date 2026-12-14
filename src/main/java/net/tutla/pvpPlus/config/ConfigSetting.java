package net.tutla.pvpPlus.config;

public enum ConfigSetting {
    HUB_LOCATION("hub_location", SettingType.LOCATION, "Teleport destination after fights", null),
    RESTORE_INVENTORY("restore_inventory", SettingType.BOOLEAN,
            "Give players their own items, XP, effects and game mode back after a fight", true);

    public final String key;
    public final SettingType type;
    public final String description;
    /** Value used when config.yml doesn't set this key (null for location settings). */
    public final Object defaultValue;

    ConfigSetting(String key, SettingType type, String description, Object defaultValue) {
        this.key = key;
        this.type = type;
        this.description = description;
        this.defaultValue = defaultValue;
    }

    public static ConfigSetting fromKey(String key) {
        for (ConfigSetting s : values()) {
            if (s.key.equalsIgnoreCase(key)) return s;
        }
        return null;
    }
}
