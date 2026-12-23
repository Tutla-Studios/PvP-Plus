package net.tutla.pvpPlus.ctml;

import net.tutla.pvpPlus.config.ConfigSetting;

public enum CtmlPageType {
    QUEUE("queue", "kit", ConfigSetting.CTML_QUEUE_FILE),
    DUEL("duel", null, ConfigSetting.CTML_DUEL_FILE),
    KIT_SELECT("kit-select", "kit", ConfigSetting.CTML_KIT_SELECT_FILE),
    ARENA_SELECT("arena-select", "arena", ConfigSetting.CTML_ARENA_SELECT_FILE),
    HOLOGRAM("hologram", "kit", ConfigSetting.CTML_HOLOGRAM_FILE);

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
