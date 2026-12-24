package net.tutla.pvpPlus.hologram;

import net.tutla.pvpPlus.rating.RankedManager;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.LeaderboardOptions;
import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsPeriod;
import org.bukkit.Location;

/**
 * A placed hologram. Everything after the place is only used by leaderboards. The kit is null for all kits,
 * and places is 0 to show as many as the config says.
 */
public record Hologram(HologramTemplate template, HologramManager.Placement at, StatType stat, String kit,
                       StatsPeriod period, int places) {

    public static Hologram create(HologramTemplate template, Location at, StatType stat, String kit) {
        return new Hologram(template, HologramManager.Placement.of(at), stat, kit, StatsPeriod.ALL, 0);
    }

    public Hologram moveTo(Location to) {
        return new Hologram(template, HologramManager.Placement.of(to), stat, kit, period, places);
    }

    public Hologram withStat(StatType newStat) {
        return new Hologram(template, at, newStat, kit, period, places);
    }

    public Hologram withKit(String newKit) {
        return new Hologram(template, at, stat, newKit, period, places);
    }

    public Hologram withPeriod(StatsPeriod newPeriod) {
        return new Hologram(template, at, stat, kit, newPeriod, places);
    }

    public Hologram withPlaces(int newPlaces) {
        return new Hologram(template, at, stat, kit, period, newPlaces);
    }

    public Leaderboard.Key board() {
        return new Leaderboard.Key(stat, kit, period);
    }

    public int shownPlaces() {
        return places > 0 ? places : LeaderboardOptions.places();
    }

    /** It is hidden while the feature it belongs to is turned off. */
    public boolean isAvailable() {
        return switch (template) {
            case QUEUE -> true;
            case RANKED -> RankedManager.isEnabled();
            case LEADERBOARD -> stat.isAvailable();
            case STATS -> StatsManager.isEnabled();
        };
    }
}
