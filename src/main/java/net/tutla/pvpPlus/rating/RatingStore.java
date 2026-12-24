package net.tutla.pvpPlus.rating;

import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.stats.StatsManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Every Elo rating, tier and tier tester. All of it is kept in memory, and each change is also written to
 * stats.db. Only used on the main thread, and only filled once isReady().
 */
public final class RatingStore {
    /** Someone's Elo with one kit. */
    public record Rating(UUID player, String kit, int elo, int wins, int losses) {}

    /** The tier is the id of a tier, which may not exist anymore. */
    public record HeldTier(UUID player, String kit, String tier, long given) {}

    /** The kit is empty for testers of every kit. */
    public record Tester(UUID player, String kit) {
        boolean covers(String otherKit) {
            return kit.isEmpty() || kit.equalsIgnoreCase(otherKit);
        }
    }

    /** A finished test the tester has yet to choose a tier for. The rounds are the player's. */
    public record PendingTest(UUID tester, UUID player, String kit, int won, int lost) {
        boolean isSame(PendingTest other) {
            return tester.equals(other.tester) && player.equals(other.player) && kit.equalsIgnoreCase(other.kit);
        }
    }

    public record Target(UUID uuid, String name) {}

    private enum State { EMPTY, LOADING, READY, FAILED }

    private final StatsManager database;
    private final Map<UUID, String> names = new HashMap<>();
    private final Map<String, Map<UUID, Rating>> ratings = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String, Map<UUID, HeldTier>> tiers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<Tester> testers = new HashSet<>();
    private final List<PendingTest> pending = new ArrayList<>();
    private State state = State.EMPTY;

    public RatingStore(StatsManager database) {
        this.database = database;
    }

    /** Does nothing if it is loaded already. */
    public void load() {
        if (state == State.LOADING || state == State.READY) return;
        state = State.LOADING;
        database.read(RatingTables::load, saved -> {
            if (saved == null) {
                state = State.FAILED;
                return;
            }
            names.putAll(saved.names());
            saved.ratings().forEach(rating -> of(ratings, rating.kit()).put(rating.player(), rating));
            saved.tiers().forEach(tier -> of(tiers, tier.kit()).put(tier.player(), tier));
            testers.addAll(saved.testers());
            pending.addAll(saved.pending());
            state = State.READY;
        });
    }

    public boolean isReady() {
        return state == State.READY;
    }

    /** Tells the player if there is nothing to work with yet. */
    boolean checkReady(Player player) {
        if (isReady()) return true;
        Messages.send(player, state == State.FAILED ? "error.stats-failed" : "error.ratings-loading");
        return false;
    }

    private static <T> Map<UUID, T> of(Map<String, Map<UUID, T>> all, String kit) {
        return all.computeIfAbsent(kit, k -> new HashMap<>());
    }

    // -------------------------------------------------------------------------
    // Players
    // -------------------------------------------------------------------------

    public String name(UUID player) {
        Player online = Bukkit.getPlayer(player);
        if (online != null) return online.getName();
        String name = names.get(player);
        return name != null ? name : player.toString().substring(0, 8);
    }

    /** Someone who is online, has a rating or tier, or was on this server recently. Null if there is no one. */
    public Target find(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return new Target(online.getUniqueId(), online.getName());
        for (Map.Entry<UUID, String> known : names.entrySet()) {
            if (known.getValue().equalsIgnoreCase(name)) return new Target(known.getKey(), known.getValue());
        }
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        return cached == null || cached.getName() == null ? null : new Target(cached.getUniqueId(), cached.getName());
    }

    // -------------------------------------------------------------------------
    // Elo
    // -------------------------------------------------------------------------

    /** Null if the player has never played ranked with this kit. */
    public Rating rating(UUID player, String kit) {
        Map<UUID, Rating> ofKit = ratings.get(kit);
        return ofKit == null ? null : ofKit.get(player);
    }

    public Collection<Rating> ratings(String kit) {
        Map<UUID, Rating> ofKit = ratings.get(kit);
        return ofKit == null ? List.of() : ofKit.values();
    }

    public List<Rating> ratings(UUID player) {
        return ratings.values().stream().map(ofKit -> ofKit.get(player)).filter(rating -> rating != null).toList();
    }

    public Set<UUID> ratedPlayers() {
        Set<UUID> players = new HashSet<>();
        ratings.values().forEach(ofKit -> players.addAll(ofKit.keySet()));
        return players;
    }

    /** Saves all of them or none. The names belong to the ratings in the same order. */
    void save(List<Rating> changed, List<String> playerNames) {
        for (int i = 0; i < changed.size(); i++) {
            Rating rating = changed.get(i);
            of(ratings, rating.kit()).put(rating.player(), rating);
            names.put(rating.player(), playerNames.get(i));
        }
        database.write("Could not save Elo ratings", db -> {
            for (int i = 0; i < changed.size(); i++) {
                RatingTables.savePlayer(db, changed.get(i).player(), playerNames.get(i));
                RatingTables.saveRating(db, changed.get(i));
            }
        });
    }

    /** Null stands for every player or every kit. */
    void deleteRatings(UUID player, String kit) {
        for (String each : List.copyOf(ratings.keySet())) {
            if (kit != null && !kit.equalsIgnoreCase(each)) continue;
            if (player == null) ratings.remove(each);
            else ratings.get(each).remove(player);
        }
        database.write("Could not reset Elo ratings", db -> RatingTables.deleteRatings(db, player, kit));
    }

    // -------------------------------------------------------------------------
    // Tiers
    // -------------------------------------------------------------------------

    public HeldTier tier(UUID player, String kit) {
        Map<UUID, HeldTier> ofKit = tiers.get(kit);
        return ofKit == null ? null : ofKit.get(player);
    }

    public Collection<HeldTier> tiers(String kit) {
        Map<UUID, HeldTier> ofKit = tiers.get(kit);
        return ofKit == null ? List.of() : ofKit.values();
    }

    public List<HeldTier> tiers(UUID player) {
        return tiers.values().stream().map(ofKit -> ofKit.get(player)).filter(tier -> tier != null).toList();
    }

    void saveTier(HeldTier tier, String playerName) {
        of(tiers, tier.kit()).put(tier.player(), tier);
        names.put(tier.player(), playerName);
        database.write("Could not save a tier", db -> {
            RatingTables.savePlayer(db, tier.player(), playerName);
            RatingTables.saveTier(db, tier);
        });
    }

    boolean deleteTier(UUID player, String kit) {
        Map<UUID, HeldTier> ofKit = tiers.get(kit);
        if (ofKit == null || ofKit.remove(player) == null) return false;
        database.write("Could not remove a tier", db -> RatingTables.deleteTier(db, player, kit));
        return true;
    }

    // -------------------------------------------------------------------------
    // Testers
    // -------------------------------------------------------------------------

    public Set<Tester> testers() {
        return Set.copyOf(testers);
    }

    boolean isTester(UUID player, String kit) {
        return testers.stream().anyMatch(tester -> tester.player().equals(player) && tester.covers(kit));
    }

    boolean addTester(Tester tester, String playerName) {
        if (!testers.add(tester)) return false;
        names.put(tester.player(), playerName);
        database.write("Could not save a tier tester", db -> {
            RatingTables.savePlayer(db, tester.player(), playerName);
            RatingTables.saveTester(db, tester);
        });
        return true;
    }

    boolean removeTester(Tester tester) {
        if (!testers.remove(tester)) return false;
        database.write("Could not remove a tier tester", db -> RatingTables.deleteTester(db, tester));
        return true;
    }

    List<PendingTest> pending(UUID tester) {
        return pending.stream().filter(test -> test.tester().equals(tester)).toList();
    }

    /** Replaces an older test of the same player and kit by this tester. */
    void addPending(PendingTest test, String playerName) {
        pending.removeIf(test::isSame);
        pending.add(test);
        names.put(test.player(), playerName);
        database.write("Could not save the result of a tier test", db -> {
            RatingTables.savePlayer(db, test.player(), playerName);
            RatingTables.savePending(db, test);
        });
    }

    /** Returns false if it was dealt with already. */
    boolean removePending(PendingTest test) {
        if (!pending.remove(test)) return false;
        database.write("Could not remove a tier test", db -> RatingTables.deletePending(db, test));
        return true;
    }
}
