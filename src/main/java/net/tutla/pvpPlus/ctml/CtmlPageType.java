package net.tutla.pvpPlus.ctml;

import net.tutla.pvpPlus.config.ConfigSetting;

public enum CtmlPageType {
    QUEUE("queue", "kit", ConfigSetting.CTML_QUEUE_FILE),
    DUEL("duel", null, ConfigSetting.CTML_DUEL_FILE),
    KIT_SELECT("kit-select", "kit", ConfigSetting.CTML_KIT_SELECT_FILE),
    ARENA_SELECT("arena-select", "arena", ConfigSetting.CTML_ARENA_SELECT_FILE),
    HOLOGRAM("hologram", "kit", ConfigSetting.CTML_HOLOGRAM_FILE),
    RANKED_HOLOGRAM("ranked-hologram", "kit", ConfigSetting.CTML_RANKED_HOLOGRAM_FILE),
    LEADERBOARD_HOLOGRAM("leaderboard-hologram", "place", ConfigSetting.CTML_LEADERBOARD_HOLOGRAM_FILE),
    STATS_HOLOGRAM("stats-hologram", null, ConfigSetting.CTML_STATS_HOLOGRAM_FILE),
    STATS("stats", "kit", ConfigSetting.CTML_STATS_FILE),
    STATS_KIT("stats-kit", "fight", ConfigSetting.CTML_STATS_KIT_FILE),
    LEADERBOARD("leaderboard", "place", ConfigSetting.CTML_LEADERBOARD_FILE),
    CUSTOM_QUEUE("custom-queue", "proposal", ConfigSetting.CTML_CUSTOM_QUEUE_FILE),
    MY_KITS("my-kits", "kit", ConfigSetting.CTML_MY_KITS_FILE),
    KIT_SETTINGS("kit-settings", null, ConfigSetting.CTML_KIT_SETTINGS_FILE);

    public final String fileName;
    /** What each row shows, or null if the page has no list. The list's element id is this plus "s". */
    public final String row;
    public final ConfigSetting setting;

    CtmlPageType(String fileName, String row, ConfigSetting setting) {
        this.fileName = fileName;
        this.row = row;
        this.setting = setting;
    }
}
