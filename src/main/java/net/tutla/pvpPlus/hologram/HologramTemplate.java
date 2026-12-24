package net.tutla.pvpPlus.hologram;

import java.util.Arrays;
import java.util.List;

/** The kinds of holograms that can be placed. */
public enum HologramTemplate {
    QUEUE("queue"),
    RANKED("ranked"),
    LEADERBOARD("leaderboard"),
    /** Everyone sees their own statistics. */
    STATS("stats");

    public final String key;

    HologramTemplate(String key) {
        this.key = key;
    }

    public static HologramTemplate fromKey(String key) {
        for (HologramTemplate template : values()) {
            if (template.key.equalsIgnoreCase(key)) return template;
        }
        return null;
    }

    public static List<String> keys() {
        return Arrays.stream(values()).map(template -> template.key).toList();
    }
}
