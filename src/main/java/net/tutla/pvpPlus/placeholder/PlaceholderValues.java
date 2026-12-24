package net.tutla.pvpPlus.placeholder;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.fight.Fight;
import net.tutla.pvpPlus.party.Party;
import net.tutla.pvpPlus.queue.CustomQueue;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.rating.League;
import net.tutla.pvpPlus.rating.RankedManager;
import net.tutla.pvpPlus.rating.Tier;
import net.tutla.pvpPlus.rating.TierManager;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.PlayerStats;
import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsPeriod;
import net.tutla.pvpPlus.stats.StatsReport;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Works out what a placeholder shows. Null means there is no such placeholder.
 * Everything is read on the main thread. Requests from other threads get the last known value.
 */
final class PlaceholderValues {
    private static final long REFRESH_MILLIS = 1_000;
    private static final long OFFLINE_REFRESH_MILLIS = 30_000; // StatsManager only caches online players
    private static final long UNUSED_MILLIS = 60_000;
    private static final int MAX_RANK = ConfigSetting.LEADERBOARD_PLACES.max;

    /** The player is null if the placeholder isn't shown to anyone in particular. */
    private record Request(UUID player, String params) {}

    private static final class CachedValue {
        volatile String value;
        volatile long askedAt, usedAt;

        CachedValue(String value) {
            this.value = value;
        }
    }

    private static final class CachedReport {
        StatsReport report; // null until it is loaded
        long askedAt, usedAt;
    }

    private final PvpPlus plugin;
    private final Map<Request, CachedValue> values = new ConcurrentHashMap<>(); // for other threads

    // Only used on the main thread. They keep the last result while a new one is loading.
    private final Map<UUID, CachedReport> reports = new HashMap<>();
    private final Map<Leaderboard.Key, Leaderboard> boards = new HashMap<>();
    private long cleanedAt = 0;

    PlaceholderValues(PvpPlus plugin) {
        this.plugin = plugin;
    }

    String get(OfflinePlayer player, String text) {
        if (!plugin.isEnabled()) return none();
        UUID uuid = player == null ? null : player.getUniqueId();
        String params = text.toLowerCase(Locale.ROOT);
        if (Bukkit.isPrimaryThread()) return read(uuid, params);

        long now = System.currentTimeMillis();
        CachedValue cached = values.computeIfAbsent(new Request(uuid, params), request -> new CachedValue(none()));
        cached.usedAt = now;
        if (now - cached.askedAt >= REFRESH_MILLIS) {
            cached.askedAt = now;
            try {
                Bukkit.getScheduler().runTask(plugin, () -> cached.value = read(uuid, params));
            } catch (IllegalPluginAccessException e) {
                // The server is stopping
            }
        }
        return cached.value;
    }

    static String none() {
        return Messages.getPlain("placeholders.none");
    }

    private String read(UUID uuid, String params) {
        removeUnused();
        String[] parts = params.split("_", 2);
        String rest = parts.length > 1 ? parts[1] : "";
        Player player = uuid == null ? null : Bukkit.getPlayer(uuid);
        return switch (parts[0]) {
            case "stat" -> stat(uuid, rest);
            case "top" -> top(StatsPeriod.ALL, rest);
            case "top-month" -> top(StatsPeriod.MONTH, rest);
            case "top-week" -> top(StatsPeriod.WEEK, rest);
            case "rank" -> rank(uuid, rest);
            case "elo", "league" -> rating(uuid, rest, parts[0].equals("league"));
            case "tier" -> tier(uuid, rest);
            case "fight" -> FightValues.read(findFight(player), uuid, rest);
            case "arena" -> arena(rest);
            case "queue" -> queue(player, rest);
            case "party" -> party(player, rest);
            case "fights" -> rest.isEmpty() ? String.valueOf(plugin.getFightManager().getAllFights().size()) : null;
            case "fighters" -> rest.isEmpty() ? String.valueOf(plugin.getFightManager().getAllFights().stream()
                    .mapToInt(fight -> fight.getAllParticipants().size()).sum()) : null;
            default -> null;
        };
    }

    // -------------------------------------------------------------------------
    // Statistics
    // -------------------------------------------------------------------------

    /** stat_[stat] or stat_[stat]_[kit] */
    private String stat(UUID uuid, String text) {
        String[] parts = text.split("_", 2);
        if (!PlayerStats.EMPTY.describe().containsKey(parts[0])) return null;
        String kit = parts.length > 1 ? StatsManager.parseKit(parts[1]) : null;
        if (parts.length > 1 && kit == null) return null;
        if (uuid == null || !StatsManager.isEnabled()) return none();
        StatsReport report = report(uuid);
        return report == null ? none() : String.valueOf(report.of(kit).describe().get(parts[0]));
    }

    /** top_[stat]_[rank]_name or top_[stat]_[rank]_value, and then _[kit] */
    private String top(StatsPeriod period, String text) {
        String[] parts = text.split("_", 4);
        if (parts.length < 3 || !parts[1].matches("[1-9]\\d?")) return null;
        int rank = Integer.parseInt(parts[1]);
        boolean name = parts[2].equals("name");
        if (rank > MAX_RANK || !name && !parts[2].equals("value")) return null;
        Leaderboard.Key key = key(parts[0], parts.length > 3 ? parts[3] : null, period);
        if (key == null) return null;
        Leaderboard board = board(key);
        List<Leaderboard.Place> top = board == null ? List.of() : board.top(rank);
        if (top.size() < rank) return none();
        Leaderboard.Place place = top.get(rank - 1);
        return name ? place.name() : board.format(place);
    }

    /** rank_[stat] or rank_[stat]_[kit] */
    private String rank(UUID uuid, String text) {
        String[] parts = text.split("_", 2);
        Leaderboard.Key key = key(parts[0], parts.length > 1 ? parts[1] : null, StatsPeriod.ALL);
        if (key == null) return null;
        Leaderboard board = uuid == null ? null : board(key);
        Leaderboard.Place place = board == null ? null : board.of(uuid);
        return place == null ? none() : String.valueOf(place.rank());
    }

    /** elo, elo_[kit], league or league_[kit] */
    private String rating(UUID uuid, String kitText, boolean showLeague) {
        String kit = kitText.isEmpty() ? null : serverKit(kitText);
        if (!kitText.isEmpty() && kit == null) return null;
        Integer elo = uuid == null || !RankedManager.isEnabled() ? null : plugin.getRankedManager().elo(uuid, kit);
        if (elo == null) return none();
        if (!showLeague) return String.valueOf(elo);
        League.Step league = plugin.getRankedManager().league(elo, kit);
        return league == null ? none() : league.name();
    }

    /** tier_[kit] */
    private String tier(UUID uuid, String kitText) {
        String kit = serverKit(kitText);
        if (kit == null) return null;
        Tier tier = uuid == null || !TierManager.isEnabled() ? null : plugin.getTierManager().tier(uuid, kit);
        return tier == null ? none() : tier.name();
    }

    /** Null if there is no such server kit. */
    private static String serverKit(String text) {
        String kit = StatsManager.parseKit(text);
        return StatsManager.CUSTOM_KIT.equals(kit) ? null : kit;
    }

    /** Null if there is no such stat or kit. The kit text is null for all kits. */
    private static Leaderboard.Key key(String statText, String kitText, StatsPeriod period) {
        StatType stat = StatType.fromKey(statText);
        String kit = kitText == null ? null : StatsManager.parseKit(kitText);
        if (stat == null || kitText != null && kit == null) return null;
        return new Leaderboard.Key(stat, kit, period);
    }

    private Leaderboard board(Leaderboard.Key key) {
        if (!key.stat().isAvailable()) return null;
        plugin.getStatsManager().leaderboard(key, board -> {
            if (board != null) boards.put(key, board);
        });
        return boards.get(key);
    }

    private StatsReport report(UUID uuid) {
        CachedReport cached = reports.computeIfAbsent(uuid, id -> new CachedReport());
        long now = System.currentTimeMillis();
        cached.usedAt = now;
        OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
        if (now - cached.askedAt >= (player.isOnline() ? REFRESH_MILLIS : OFFLINE_REFRESH_MILLIS)) {
            cached.askedAt = now;
            String name = player.getName();
            plugin.getStatsManager().report(uuid, name == null ? "" : name, report -> {
                if (report != null) cached.report = report;
            });
        }
        return cached.report;
    }

    // -------------------------------------------------------------------------
    // Fights, queues and parties
    // -------------------------------------------------------------------------

    /** The fight the player is in or watches. */
    private Fight findFight(Player player) {
        if (player == null) return null;
        Fight fight = plugin.getFightManager().getFight(player);
        return fight != null ? fight : plugin.getFightManager().getSpectatedFight(player);
    }

    /** arena_[value]_[arena] */
    private String arena(String text) {
        String[] parts = text.split("_", 2);
        Arena arena = parts.length < 2 ? null : plugin.getArenaManager().getArena(parts[1]);
        if (arena == null || FightValues.OWN.contains(parts[0])) return null;
        return FightValues.read(plugin.getFightManager().getFightIn(arena), null, parts[0]);
    }

    /** queue_kit, queue_size, queue_size_[kit], queue_ranked-size or queue_ranked-size_[kit] */
    private String queue(Player player, String text) {
        CustomQueue customQueue = plugin.getCustomQueue();
        if (text.equals("kit")) {
            if (player == null) return none();
            String kit = plugin.getQueueManager().getQueuedKit(player);
            if (kit == null) kit = plugin.getRankedQueue().getQueuedKit(player);
            if (kit == null) kit = plugin.getTierQueue().getQueuedKit(player);
            if (kit != null) return kit;
            return customQueue.getProposals().stream()
                    .filter(proposal -> proposal.player().equals(player.getUniqueId()))
                    .map(proposal -> proposal.kit().getName())
                    .findFirst().orElseGet(PlaceholderValues::none);
        }
        if (text.equals("size")) {
            return String.valueOf(plugin.getQueueManager().getTotalQueueSize() + customQueue.size());
        }
        if (text.equals("ranked-size")) return String.valueOf(plugin.getRankedQueue().getTotalQueueSize());
        if (text.startsWith("ranked-size_")) {
            String kit = serverKit(text.substring("ranked-size_".length()));
            return kit == null ? null : String.valueOf(plugin.getRankedQueue().getQueueSize(kit));
        }
        if (!text.startsWith("size_")) return null;
        String kit = StatsManager.parseKit(text.substring("size_".length()));
        if (kit == null) return null;
        return String.valueOf(kit.equals(StatsManager.CUSTOM_KIT)
                ? customQueue.size() : plugin.getQueueManager().getQueueSize(kit));
    }

    private String party(Player player, String text) {
        Party party = player == null ? null : plugin.getPartyManager().getParty(player);
        return switch (text) {
            case "size" -> String.valueOf(party == null ? 0 : party.size());
            case "leader" -> {
                String name = party == null ? null : Bukkit.getOfflinePlayer(party.getLeader()).getName();
                yield name == null ? none() : name;
            }
            default -> null;
        };
    }

    private void removeUnused() {
        long now = System.currentTimeMillis();
        if (now - cleanedAt < UNUSED_MILLIS) return;
        cleanedAt = now;
        values.values().removeIf(value -> now - value.usedAt > UNUSED_MILLIS);
        reports.values().removeIf(report -> now - report.usedAt > UNUSED_MILLIS);
    }
}
