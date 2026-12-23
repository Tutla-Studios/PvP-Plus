package net.tutla.pvpPlus.stats;

import java.util.List;
import java.util.UUID;

/** Everything shown about one player. Kits are sorted by how often they were played. */
public record StatsReport(UUID uuid, String name, PlayerStats overall, List<PlayerStats> kits) {

    /** The totals of one kit (null for all kits), which are empty if the player never used it. */
    public PlayerStats of(String kit) {
        if (kit == null) return overall;
        for (PlayerStats stats : kits) {
            if (stats.kit.equalsIgnoreCase(kit)) return stats;
        }
        return new PlayerStats(kit);
    }
}
