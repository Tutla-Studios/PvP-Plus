package net.tutla.pvpPlus.stats;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.fight.FightTeam;
import net.tutla.pvpPlus.fight.FightType;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Records finished fights and answers questions about them. The database is only used on its own
 * thread. Everything here is called on the main thread, and callbacks run there too.
 * Callbacks get null if the database could not be read.
 */
public final class StatsManager {
    /** Stands for all kits made by players, since their names aren't unique. Server kits always have a name. */
    public static final String CUSTOM_KIT = "";

    private static final long REFRESH_MILLIS = 30_000;
    private static final long MAX_AGE_MILLIS = 600_000; // fights also drop out of the last 7 or 30 days

    public interface DatabaseQuery<T> {
        T run(Connection db) throws SQLException;
    }

    public interface DatabaseChange {
        void run(Connection db) throws SQLException;
    }

    private interface Query<T> {
        T run() throws SQLException;
    }

    /** Fights saved so far when it was requested tells whether it is out of date. */
    private record CachedBoard(Leaderboard board, int saves, long loadedAt) {}

    private final JavaPlugin plugin;
    private final StatsDatabase database;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(task -> new Thread(task, "PvP+ stats"));

    private final Map<Leaderboard.Key, CachedBoard> boards = new HashMap<>();
    private final Map<Leaderboard.Key, List<Consumer<Leaderboard>>> waitingForBoard = new HashMap<>();
    private final Map<UUID, StatsReport> reports = new HashMap<>(); // of online players
    private final Map<UUID, List<Consumer<StatsReport>>> waitingForReport = new HashMap<>();
    private int saves = 0;
    private long reportFailedAt = 0;

    public StatsManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.database = new StatsDatabase(new File(plugin.getDataFolder(), "stats.db"));
    }

    public static boolean isEnabled() {
        return PvpPlus.getInstance().getPluginConfig().getBoolean(ConfigSetting.STATS);
    }

    /** Tells the player if statistics are turned off. */
    public static boolean checkAccess(Player player) {
        if (isEnabled()) return true;
        Messages.send(player, "error.stats-disabled");
        return false;
    }

    // -------------------------------------------------------------------------
    // Recording
    // -------------------------------------------------------------------------

    /** Null if statistics are turned off. */
    public FightStats begin(FightType type, List<FightTeam> teams, Kit kit) {
        if (type == FightType.TIER_TEST) return null; // tests don't count
        return isEnabled() ? new FightStats(kit.isPlayerMade() ? CUSTOM_KIT : kit.getName(), type, teams) : null;
    }

    public void save(FightStats stats, FightTeam winner) {
        if (stats == null || !isEnabled()) return;
        FightRecord fight = stats.finish(winner);
        saves++;
        fight.fighters().forEach(fighter -> reports.remove(fighter.uuid()));
        executor.execute(() -> {
            try {
                database.save(fight);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not save the statistics of a fight", e);
            }
        });
    }

    /** Boards are loaded again with the new settings. */
    public void clearBoards() {
        boards.clear();
    }

    public void forget(Player player) {
        reports.remove(player.getUniqueId());
    }

    /** Waits for fights that are still being saved. */
    public void shutdown() {
        executor.execute(() -> {
            try {
                database.close();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.WARNING, "Could not close stats.db", e);
            }
        });
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Saving statistics took too long, the last fights may be missing");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // -------------------------------------------------------------------------
    // Reading
    // -------------------------------------------------------------------------

    public void report(UUID uuid, String name, Consumer<StatsReport> callback) {
        StatsReport cached = reports.get(uuid);
        if (cached != null) {
            callback.accept(cached);
            return;
        }
        if (System.currentTimeMillis() - reportFailedAt < REFRESH_MILLIS) { // holograms ask every second
            callback.accept(null);
            return;
        }
        if (!enqueue(waitingForReport, uuid, callback)) return;
        int savesBefore = saves;
        query(() -> database.report(uuid, name), report -> {
            if (report == null) reportFailedAt = System.currentTimeMillis();
            else if (savesBefore == saves && Bukkit.getPlayer(uuid) != null) reports.put(uuid, report);
            finish(waitingForReport, uuid, report);
        });
    }

    /** Finds a player who may be offline. The callback gets null if nobody with this name has fought. */
    public void findPlayer(String name, Consumer<UUID> callback) {
        query(() -> database.findPlayer(name), callback);
    }

    public void recent(UUID uuid, String kit, Consumer<List<RecentFight>> callback) {
        query(() -> database.recent(uuid, kit), callback);
    }

    public void leaderboard(Leaderboard.Key key, Consumer<Leaderboard> callback) {
        PvpPlus pvpPlus = PvpPlus.getInstance();
        if (!key.stat().isCounted()) {
            boolean ready = key.stat().isAvailable() && pvpPlus.getRatingStore().isReady();
            callback.accept(!ready ? null : key.stat() == StatType.ELO
                    ? pvpPlus.getRankedManager().board(key.kit()) : pvpPlus.getTierManager().board(key.kit()));
            return;
        }
        long refreshMillis = 1000L * pvpPlus.getPluginConfig().getInt(ConfigSetting.LEADERBOARD_REFRESH_SECONDS);
        int minFights = pvpPlus.getPluginConfig().getInt(ConfigSetting.LEADERBOARD_MIN_FIGHTS);
        CachedBoard cached = boards.get(key);
        long now = System.currentTimeMillis();
        if (cached != null) {
            long age = now - cached.loadedAt();
            if (age < refreshMillis || cached.saves() == saves && age < MAX_AGE_MILLIS) {
                callback.accept(cached.board());
                return;
            }
        }
        if (!enqueue(waitingForBoard, key, callback)) return;
        int savesBefore = saves;
        query(() -> database.leaderboard(key, minFights), board -> {
            boards.values().removeIf(old -> now - old.loadedAt() > MAX_AGE_MILLIS);
            // A failure is remembered too, so holograms don't try again every second
            boards.put(key, new CachedBoard(board, board == null ? -1 : savesBefore, now));
            finish(waitingForBoard, key, board);
        });
    }

    // -------------------------------------------------------------------------
    // Other tables in the same database, which also work while statistics are off
    // -------------------------------------------------------------------------

    public <T> void read(DatabaseQuery<T> query, Consumer<T> callback) {
        query(() -> query.run(database.open()), callback);
    }

    /** Everything in the change is saved, or nothing if it fails. */
    public void write(String failure, DatabaseChange change) {
        executor.execute(() -> {
            try {
                database.change(change);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, failure, e);
            }
        });
    }

    /** Returns false if the same thing is being loaded already. */
    private static <K, T> boolean enqueue(Map<K, List<Consumer<T>>> waiting, K key, Consumer<T> callback) {
        List<Consumer<T>> callbacks = waiting.get(key);
        if (callbacks != null) {
            callbacks.add(callback);
            return false;
        }
        waiting.put(key, new ArrayList<>(List.of(callback)));
        return true;
    }

    private static <K, T> void finish(Map<K, List<Consumer<T>>> waiting, K key, T result) {
        waiting.remove(key).forEach(callback -> callback.accept(result));
    }

    private <T> void query(Query<T> query, Consumer<T> callback) {
        executor.execute(() -> {
            T result = null;
            try {
                result = query.run();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not read stats.db", e);
            }
            T found = result;
            try {
                if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, () -> callback.accept(found));
            } catch (IllegalPluginAccessException e) {
                // The server is stopping, so nobody is waiting for this anymore
            }
        });
    }

    // -------------------------------------------------------------------------
    // Kits
    // -------------------------------------------------------------------------

    /** What leaderboards can be limited to: null for all kits, then the server kits, then custom kits. */
    public static List<String> kitChoices() {
        List<String> choices = new ArrayList<>();
        choices.add(null);
        PvpPlus.getInstance().getKitManager().getServerKits().stream()
                .map(Kit::getName)
                .sorted(Comparator.naturalOrder())
                .forEach(choices::add);
        choices.add(CUSTOM_KIT);
        return choices;
    }

    /** Turns what a player typed into one of the choices. Null if there is no such kit. */
    public static String parseKit(String text) {
        for (String kit : kitChoices()) {
            if (kit != null && !kit.equals(CUSTOM_KIT) && kit.equalsIgnoreCase(text)) return kit;
        }
        return text.equalsIgnoreCase("custom") ? CUSTOM_KIT : null;
    }

    public static String kitName(String kit) {
        if (kit == null) return Messages.getPlain("stats.all-kits");
        return kit.equals(CUSTOM_KIT) ? Messages.getPlain("stats.custom-kits") : kit;
    }

    /** The server kit with this name, or null if it was deleted or stands for several kits. */
    public static Kit findKit(String name) {
        for (Kit kit : PvpPlus.getInstance().getKitManager().getServerKits()) {
            if (kit.getName().equalsIgnoreCase(name)) return kit;
        }
        return null;
    }
}
