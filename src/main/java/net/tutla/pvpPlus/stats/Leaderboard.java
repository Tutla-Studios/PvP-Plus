package net.tutla.pvpPlus.stats;

import net.tutla.pvpPlus.PvpPlus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everyone who is ranked for one stat, best first. */
public final class Leaderboard {

    /**
     * The kit is null for all kits. Elo and tiers have no periods and no custom kits, and tiers only exist
     * for single kits, so what doesn't fit the stat is replaced.
     */
    public record Key(StatType stat, String kit, StatsPeriod period) {
        public Key {
            if (!stat.isCounted()) {
                period = StatsPeriod.ALL;
                if (StatsManager.CUSTOM_KIT.equals(kit)) kit = null;
            }
            if (stat == StatType.TIER && kit == null) kit = LeaderboardOptions.firstKit();
        }
    }

    public record Place(int rank, UUID uuid, String name, double value) {}

    private final Key key;
    private final List<Place> places;
    private final Map<UUID, Place> byPlayer = new HashMap<>();

    public Leaderboard(Key key, List<Place> places) {
        this.key = key;
        this.places = places;
        for (Place place : places) byPlayer.put(place.uuid(), place);
    }

    public Key key() {
        return key;
    }

    public List<Place> top(int count) {
        return places.subList(0, Math.min(count, places.size()));
    }

    /** The player's place, or null if they aren't ranked. */
    public Place of(UUID uuid) {
        return byPlayer.get(uuid);
    }

    public String format(Place place) {
        return key.stat().format(place.value());
    }

    /** Like format, but Elo is followed by the league. */
    public String describe(Place place) {
        return key.stat() == StatType.ELO
                ? PvpPlus.getInstance().getRankedManager().describe((int) place.value(), key.kit())
                : format(place);
    }
}
