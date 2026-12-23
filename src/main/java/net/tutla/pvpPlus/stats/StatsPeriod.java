package net.tutla.pvpPlus.stats;

import net.tutla.pvpPlus.message.Messages;

import java.util.concurrent.TimeUnit;

public enum StatsPeriod {
    ALL("all", 0),
    MONTH("month", 30),
    WEEK("week", 7);

    private final String key;
    private final int days;

    StatsPeriod(String key, int days) {
        this.key = key;
        this.days = days;
    }

    public String displayName() {
        return Messages.getPlain("stats.periods." + key);
    }

    /** Fights that started before this are left out. */
    long start() {
        return days == 0 ? 0 : System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days);
    }

    public StatsPeriod next(int by) {
        return values()[Math.floorMod(ordinal() + by, values().length)];
    }
}
