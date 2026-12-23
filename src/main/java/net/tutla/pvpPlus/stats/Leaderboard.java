package net.tutla.pvpPlus.stats;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everyone who is ranked for one stat, best first. */
public final class Leaderboard {
    /** How many players the boards show. */
    public static final int SHOWN = 10;

    /** The kit is null for all kits. */
    public record Key(StatType stat, String kit, StatsPeriod period) {}

    public record Place(int rank, UUID uuid, String name, double value) {}

    private final Key key;
    private final List<Place> places;
    private final Map<UUID, Place> byPlayer = new HashMap<>();

    Leaderboard(Key key, List<Place> places) {
        this.key = key;
        this.places = places;
        for (Place place : places) byPlayer.put(place.uuid(), place);
    }

    public Key key() {
        return key;
    }

    public List<Place> top() {
        return places.subList(0, Math.min(SHOWN, places.size()));
    }

    /** The player's place, or null if they aren't ranked. */
    public Place of(UUID uuid) {
        return byPlayer.get(uuid);
    }

    public String format(Place place) {
        return key.stat().format(place.value());
    }
}
