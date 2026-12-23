package net.tutla.pvpPlus.config;

public enum ConfigSetting {
    HUB_LOCATION("hub_location", SettingType.LOCATION, null),
    RESTORE_INVENTORY("restore_inventory", SettingType.BOOLEAN, true);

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
