package net.tutla.pvpPlus.stats;

import net.tutla.pvpPlus.message.Messages;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

public enum StatsPeriod {
    ALL("all", 0),
    MONTH("month", 30),
    WEEK("week", 7);

    public final String key;
    private final int days;

    StatsPeriod(String key, int days) {
        this.key = key;
        this.days = days;
    }

    public static StatsPeriod fromKey(String key) {
        for (StatsPeriod period : values()) {
            if (period.key.equalsIgnoreCase(key)) return period;
        }
        return null;
    }

    public static List<String> keys() {
        return Arrays.stream(values()).map(period -> period.key).toList();
    }

    public String displayName() {
        return Messages.getPlain("stats.periods." + key);
    }

    /** Fights that started before this are left out. */
    long start() {
        return days == 0 ? 0 : System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days);
    }
}
