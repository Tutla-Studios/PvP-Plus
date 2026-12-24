package net.tutla.pvpPlus.rating;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.config.PluginConfig;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.RatingStore.Rating;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsPeriod;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Elo ratings and the leagues that follow from them. */
public final class RankedManager {
    private final RatingStore store;
    private final Map<String, Leaderboard> boards = new HashMap<>(); // under "" for the average of all kits
    private List<League.Step> steps = List.of();

    public RankedManager(RatingStore store) {
        this.store = store;
    }

    public static boolean isEnabled() {
        return config().getBoolean(ConfigSetting.RANKED);
    }

    /** Tells the player if ranked is turned off or not loaded yet. */
    public static boolean checkAccess(Player player) {
        if (isEnabled()) return PvpPlus.getInstance().getRatingStore().checkReady(player);
        Messages.send(player, "error.ranked-disabled");
        return false;
    }

    /** Reads the leagues from the config again. */
    public void reload() {
        steps = League.readSteps(config().getMapList("leagues"), PvpPlus.getInstance().getLogger());
        boards.clear();
    }

    private static PluginConfig config() {
        return PvpPlus.getInstance().getPluginConfig();
    }

    // -------------------------------------------------------------------------
    // Reading
    // -------------------------------------------------------------------------

    private static int startElo() {
        return config().getInt(ConfigSetting.RANKED_START_ELO);
    }

    /** The Elo someone plays with, which is the starting Elo if they never played ranked with this kit. */
    public int eloOrStart(UUID player, String kit) {
        Integer elo = elo(player, kit);
        return elo != null ? elo : startElo();
    }

    /** Null if the player isn't rated. The kit is null for the average of the kits they played. */
    public Integer elo(UUID player, String kit) {
        if (kit != null) {
            Rating rating = store.rating(player, kit);
            return rating == null ? null : rating.elo();
        }
        List<Rating> all = store.ratings(player);
        return all.isEmpty() ? null : (int) Math.round(all.stream().mapToInt(Rating::elo).average().orElseThrow());
    }

    /**
     * The league for this Elo. The steps are spread evenly from the starting Elo to the highest one with
     * the kit, but are never narrower than the setting. Null if leagues are turned off.
     */
    public League.Step league(int elo, String kit) {
        if (steps.isEmpty() || !config().getBoolean(ConfigSetting.RANKED_LEAGUES)) return null;
        List<Leaderboard.Place> best = board(kit).top(1);
        double highest = best.isEmpty() ? startElo() : best.getFirst().value();
        double width = Math.max(config().getInt(ConfigSetting.RANKED_LEAGUE_WIDTH), (highest - startElo()) / steps.size());
        return steps.get(Math.clamp((long) Math.floor((elo - startElo()) / width), 0, steps.size() - 1));
    }

    /** The Elo and league as plain text. */
    public String describe(int elo, String kit) {
        League.Step league = league(elo, kit);
        return league == null ? String.valueOf(elo) : elo + " (" + league.name() + ")";
    }

    public Leaderboard board(String kit) {
        return boards.computeIfAbsent(kit == null ? "" : kit, k -> {
            List<UUID> players = kit == null
                    ? new ArrayList<>(store.ratedPlayers())
                    : new ArrayList<>(store.ratings(kit).stream().map(Rating::player).toList());
            Map<UUID, Integer> elo = new HashMap<>();
            players.forEach(player -> elo.put(player, elo(player, kit)));
            players.sort(Comparator.<UUID>comparingInt(player -> -elo.get(player)).thenComparing(store::name));
            List<Leaderboard.Place> places = new ArrayList<>();
            for (UUID player : players) {
                places.add(new Leaderboard.Place(places.size() + 1, player, store.name(player), elo.get(player)));
            }
            return new Leaderboard(new Leaderboard.Key(StatType.ELO, kit, StatsPeriod.ALL), places);
        });
    }

    // -------------------------------------------------------------------------
    // Changing
    // -------------------------------------------------------------------------

    /** Moves Elo from the loser to the winner of a ranked fight, and tells both. */
    public void finish(RatingStore.Target winner, RatingStore.Target loser, String kit) {
        int winnerElo = eloOrStart(winner.uuid(), kit);
        int loserElo = eloOrStart(loser.uuid(), kit);
        double expected = 1 / (1 + Math.pow(10, (loserElo - winnerElo) / 400.0));
        int change = Math.max(1, (int) Math.round(config().getInt(ConfigSetting.RANKED_K_FACTOR) * (1 - expected)));
        int lost = Math.min(change, loserElo); // nobody goes below 0

        Rating won = store.rating(winner.uuid(), kit);
        Rating beaten = store.rating(loser.uuid(), kit);
        store.save(List.of(
                new Rating(winner.uuid(), kit, winnerElo + change,
                        won == null ? 1 : won.wins() + 1, won == null ? 0 : won.losses()),
                new Rating(loser.uuid(), kit, loserElo - lost,
                        beaten == null ? 0 : beaten.wins(), beaten == null ? 1 : beaten.losses() + 1)
        ), List.of(winner.name(), loser.name()));
        boards.clear();

        tell(winner.uuid(), kit, winnerElo + change, "+" + change);
        tell(loser.uuid(), kit, loserElo - lost, "-" + lost);
    }

    private void tell(UUID uuid, String kit, int elo, String change) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) return;
        League.Step league = league(elo, kit);
        if (league == null) {
            Messages.send(player, "ranked.result", "kit", kit, "elo", elo, "change", change);
        } else {
            Messages.send(player, "ranked.result-league", "kit", kit, "elo", elo, "change", change,
                    "league", league.display());
        }
    }

    public void set(RatingStore.Target player, String kit, int elo) {
        Rating before = store.rating(player.uuid(), kit);
        store.save(List.of(new Rating(player.uuid(), kit, elo,
                before == null ? 0 : before.wins(), before == null ? 0 : before.losses())), List.of(player.name()));
        boards.clear();
    }

    /** Null stands for every player or every kit. */
    public void reset(UUID player, String kit) {
        store.deleteRatings(player, kit);
        boards.clear();
    }
}
