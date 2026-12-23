package net.tutla.pvpPlus.config;

public enum ConfigSetting {
    HUB_LOCATION("hub_location", SettingType.LOCATION);

    public final String key;
    public final SettingType type;

    ConfigSetting(String key, SettingType type) {
        this.key = key;
        this.type = type;
    }

    public static ConfigSetting fromKey(String key) {
        for (ConfigSetting s : values()) {
            if (s.key.equalsIgnoreCase(key)) return s;
        }
        return null;
    }
}
