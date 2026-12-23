package net.tutla.pvpPlus.hologram;

import net.tutla.pvpPlus.stats.StatType;
import org.bukkit.Location;

/** A placed hologram. The stat and kit are only used by leaderboards; the kit is null for all kits. */
public record Hologram(HologramTemplate template, HologramManager.Placement at, StatType stat, String kit) {

    public static Hologram create(HologramTemplate template, Location at, StatType stat, String kit) {
        return new Hologram(template, HologramManager.Placement.of(at), stat, kit);
    }

    public Hologram moveTo(Location to) {
        return new Hologram(template, HologramManager.Placement.of(to), stat, kit);
    }
}
