package net.tutla.pvpPlus.config;

import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsPeriod;

import java.util.List;

public enum ConfigSetting {
    HUB_LOCATION("hub_location", SettingType.LOCATION, null),
    RESTORE_INVENTORY("restore_inventory", SettingType.BOOLEAN, true),
    CTML_SCREENS("ctml_screens", SettingType.BOOLEAN, true),
    CTML_QUEUE_FILE("ctml_queue_file", SettingType.CTML_FILE, ""),
    CTML_DUEL_FILE("ctml_duel_file", SettingType.CTML_FILE, ""),
    CTML_KIT_SELECT_FILE("ctml_kit_select_file", SettingType.CTML_FILE, ""),
    CTML_ARENA_SELECT_FILE("ctml_arena_select_file", SettingType.CTML_FILE, ""),
    CTML_HOLOGRAM_FILE("ctml_hologram_file", SettingType.CTML_FILE, ""),
    CTML_RANKED_HOLOGRAM_FILE("ctml_ranked_hologram_file", SettingType.CTML_FILE, ""),
    CTML_LEADERBOARD_HOLOGRAM_FILE("ctml_leaderboard_hologram_file", SettingType.CTML_FILE, ""),
    CTML_STATS_HOLOGRAM_FILE("ctml_stats_hologram_file", SettingType.CTML_FILE, ""),
    CTML_CUSTOM_QUEUE_FILE("ctml_custom_queue_file", SettingType.CTML_FILE, ""),
    CTML_MY_KITS_FILE("ctml_my_kits_file", SettingType.CTML_FILE, ""),
    CTML_KIT_SETTINGS_FILE("ctml_kit_settings_file", SettingType.CTML_FILE, ""),
    CTML_STATS_FILE("ctml_stats_file", SettingType.CTML_FILE, ""),
    CTML_STATS_KIT_FILE("ctml_stats_kit_file", SettingType.CTML_FILE, ""),
    CTML_LEADERBOARD_FILE("ctml_leaderboard_file", SettingType.CTML_FILE, ""),
    STATS("stats", SettingType.BOOLEAN, false),
    LEADERBOARD_DEFAULT_STAT("leaderboard_default_stat", StatType.keys(), "wins"),
    LEADERBOARD_DEFAULT_PERIOD("leaderboard_default_period", StatsPeriod.keys(), "all"),
    LEADERBOARD_PLACES("leaderboard_places", SettingType.NUMBER, 10, 1, 27), // what fits in the inventory menu
    LEADERBOARD_MIN_FIGHTS("leaderboard_min_fights", SettingType.NUMBER, 10, 1, 1000),
    LEADERBOARD_REFRESH_SECONDS("leaderboard_refresh_seconds", SettingType.NUMBER, 30, 5, 600),
    RANKED("ranked", SettingType.BOOLEAN, false),
    RANKED_TAB("ranked_tab", SettingType.BOOLEAN, true),
    RANKED_START_ELO("ranked_start_elo", SettingType.NUMBER, 1000, 0, 10_000),
    RANKED_K_FACTOR("ranked_k_factor", SettingType.NUMBER, 32, 1, 200),
    RANKED_GAP("ranked_gap", SettingType.NUMBER, 100, 0, 10_000),
    RANKED_GAP_GROWTH("ranked_gap_growth", SettingType.NUMBER, 50, 0, 10_000),
    RANKED_LEAGUES("ranked_leagues", SettingType.BOOLEAN, true),
    RANKED_LEAGUE_WIDTH("ranked_league_width", SettingType.NUMBER, 50, 1, 1000),
    TIERS("tiers", SettingType.BOOLEAN, false),
    TIER_MODE("tier_mode", List.of("tester", "auto"), "tester"),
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
    public final List<String> choices; // only for choices

    ConfigSetting(String key, SettingType type, Object defaultValue) {
        this(key, type, defaultValue, 0, 0, List.of());
    }

    ConfigSetting(String key, SettingType type, Object defaultValue, int min, int max) {
        this(key, type, defaultValue, min, max, List.of());
    }

    ConfigSetting(String key, List<String> choices, String defaultValue) {
        this(key, SettingType.CHOICE, defaultValue, 0, 0, choices);
    }

    ConfigSetting(String key, SettingType type, Object defaultValue, int min, int max, List<String> choices) {
        this.key = key;
        this.type = type;
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
        this.choices = choices;
    }

    /** How the setting is typed in /pvpsettings: "ranked tab" for ranked_tab, "ctml file queue" for ctml_queue_file. */
    public String words() {
        String words = key.replace('_', ' ');
        if (type != SettingType.CTML_FILE) return words;
        return "ctml file " + words.substring("ctml ".length(), words.length() - " file".length());
    }

    /** Finds a setting by its words, or by its key in config.yml. */
    public static ConfigSetting fromWords(String words) {
        for (ConfigSetting s : values()) {
            if (s.words().equalsIgnoreCase(words) || s.key.equalsIgnoreCase(words.replace(' ', '_'))) return s;
        }
        return null;
    }
}
