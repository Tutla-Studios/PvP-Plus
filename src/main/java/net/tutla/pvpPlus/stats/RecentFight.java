package net.tutla.pvpPlus.stats;

import net.tutla.pvpPlus.message.Messages;

/** One line of a player's fight history. */
public record RecentFight(String kit, boolean won, int score, int otherScore, String opponents, long started) {

    public String result() {
        return Messages.getPlain(won ? "stats.won" : "stats.lost");
    }

    public String age() {
        return Messages.getPlain("stats.ago", "time",
                StatType.duration(Math.max(0, System.currentTimeMillis() - started)));
    }
}
