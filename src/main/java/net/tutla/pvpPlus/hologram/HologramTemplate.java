package net.tutla.pvpPlus.hologram;

import java.util.Arrays;
import java.util.List;

/** The kinds of holograms that can be placed. */
public enum HologramTemplate {
    QUEUE("queue", false),
    LEADERBOARD("leaderboard", true),
    /** Everyone sees their own statistics. */
    STATS("stats", true);

    public final String key;
    public final boolean needsStats;

    HologramTemplate(String key, boolean needsStats) {
        this.key = key;
        this.needsStats = needsStats;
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
