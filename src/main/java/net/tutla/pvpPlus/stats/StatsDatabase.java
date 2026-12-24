package net.tutla.pvpPlus.stats;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** stats.db, an SQLite file. Only used from the thread of StatsManager. */
final class StatsDatabase {
    private static final int RECENT_FIGHTS = 45;

    private final File file;
    private Connection connection;

    StatsDatabase(File file) {
        this.file = file;
    }

    /** Opened when it is first needed, so there is no file while statistics are off. */
    Connection open() throws SQLException {
        if (connection != null) return connection;
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("This server doesn't come with SQLite", e);
        }
        Connection opened = DriverManager.getConnection("jdbc:sqlite:" + file.getPath());
        try (Statement statement = opened.createStatement()) {
            statement.execute("PRAGMA journal_mode = WAL");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS players (
                        uuid TEXT PRIMARY KEY,
                        name TEXT NOT NULL COLLATE NOCASE,
                        seen INTEGER NOT NULL)""");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS fights (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        kit TEXT NOT NULL COLLATE NOCASE,
                        type TEXT NOT NULL,
                        ranked INTEGER NOT NULL,
                        started INTEGER NOT NULL,
                        duration INTEGER NOT NULL)""");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS fighters (
                        fight INTEGER NOT NULL REFERENCES fights(id),
                        uuid TEXT NOT NULL,
                        team INTEGER NOT NULL,
                        won INTEGER NOT NULL,
                        rounds_won INTEGER NOT NULL,
                        kills INTEGER NOT NULL,
                        deaths INTEGER NOT NULL,
                        dealt REAL NOT NULL,
                        taken REAL NOT NULL,
                        hits INTEGER NOT NULL,
                        best_combo INTEGER NOT NULL,
                        totems INTEGER NOT NULL,
                        played INTEGER NOT NULL,
                        PRIMARY KEY (fight, uuid))""");
            statement.execute("CREATE INDEX IF NOT EXISTS fighters_by_player ON fighters (uuid)");
            statement.execute("CREATE INDEX IF NOT EXISTS players_by_name ON players (name)");
        } catch (SQLException e) {
            opened.close();
            throw e;
        }
        connection = opened;
        return opened;
    }

    void close() throws SQLException {
        if (connection != null) connection.close();
        connection = null;
    }

    void save(FightRecord fight) throws SQLException {
        change(db -> insert(db, fight));
    }

    /** Runs the change as one transaction. */
    void change(StatsManager.DatabaseChange change) throws SQLException {
        Connection db = open();
        db.setAutoCommit(false);
        try {
            change.run(db);
            db.commit();
        } catch (SQLException e) {
            db.rollback();
            throw e;
        } finally {
            db.setAutoCommit(true);
        }
    }

    private static void insert(Connection db, FightRecord fight) throws SQLException {
        long id;
        try (PreparedStatement insert = db.prepareStatement(
                "INSERT INTO fights (kit, type, ranked, started, duration) VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            fill(insert, fight.kit(), fight.type(), fight.ranked() ? 1 : 0, fight.started(), fight.duration());
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("The new fight has no id");
                id = keys.getLong(1);
            }
        }
        try (PreparedStatement player = db.prepareStatement("""
                     INSERT INTO players (uuid, name, seen) VALUES (?, ?, ?)
                     ON CONFLICT (uuid) DO UPDATE SET name = excluded.name, seen = excluded.seen""");
             PreparedStatement fighter = db.prepareStatement("""
                     INSERT INTO fighters (fight, uuid, team, won, rounds_won, kills, deaths, dealt, taken,
                         hits, best_combo, totems, played)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (FightRecord.Fighter f : fight.fighters()) {
                String uuid = f.uuid().toString();
                fill(player, uuid, f.name(), fight.started());
                player.executeUpdate();
                fill(fighter, id, uuid, f.team(), f.won() ? 1 : 0, f.roundsWon(), f.kills(), f.deaths(),
                        f.dealt(), f.taken(), f.hits(), f.bestCombo(), f.totems(), f.played());
                fighter.executeUpdate();
            }
        }
    }

    /** The player with this name who fought last, or null. */
    UUID findPlayer(String name) throws SQLException {
        try (PreparedStatement query = open().prepareStatement(
                "SELECT uuid FROM players WHERE name = ? ORDER BY seen DESC LIMIT 1")) {
            fill(query, name);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? UUID.fromString(row.getString(1)) : null;
            }
        }
    }

    /** The name is used if the player has never fought. */
    StatsReport report(UUID uuid, String name) throws SQLException {
        PlayerStats overall = new PlayerStats(null);
        Map<String, PlayerStats> kits = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        try (PreparedStatement query = open().prepareStatement("""
                SELECT f.kit, f.ranked, n.name, p.* FROM fighters p
                JOIN fights f ON f.id = p.fight
                JOIN players n ON n.uuid = p.uuid
                WHERE p.uuid = ? ORDER BY f.id""")) {
            fill(query, uuid.toString());
            try (ResultSet row = query.executeQuery()) {
                while (row.next()) {
                    name = row.getString("name");
                    boolean ranked = row.getInt("ranked") == 1;
                    FightRecord.Fighter fight = new FightRecord.Fighter(uuid, name, row.getInt("team"),
                            row.getInt("won") == 1, row.getInt("rounds_won"), row.getInt("kills"),
                            row.getInt("deaths"), row.getDouble("dealt"), row.getDouble("taken"),
                            row.getInt("hits"), row.getInt("best_combo"), row.getInt("totems"),
                            row.getLong("played"));
                    overall.add(ranked, fight);
                    kits.computeIfAbsent(row.getString("kit"), PlayerStats::new).add(ranked, fight);
                }
            }
        }
        List<PlayerStats> sorted = new ArrayList<>(kits.values());
        sorted.sort(Comparator.comparingInt(PlayerStats::fights).reversed());
        return new StatsReport(uuid, name, overall, sorted);
    }

    /** The player's last fights, newest first. The kit is null for all kits. */
    List<RecentFight> recent(UUID uuid, String kit) throws SQLException {
        String sql = """
                SELECT f.kit, f.started, p.won, p.rounds_won,
                    (SELECT MAX(o.rounds_won) FROM fighters o WHERE o.fight = f.id AND o.team <> p.team) AS other_score,
                    (SELECT group_concat(n.name, ', ') FROM fighters o JOIN players n ON n.uuid = o.uuid
                        WHERE o.fight = f.id AND o.team <> p.team) AS opponents
                FROM fighters p JOIN fights f ON f.id = p.fight
                WHERE p.uuid = ?""" + (kit == null ? "" : " AND f.kit = ?")
                + " ORDER BY f.id DESC LIMIT " + RECENT_FIGHTS;
        List<RecentFight> fights = new ArrayList<>();
        try (PreparedStatement query = open().prepareStatement(sql)) {
            if (kit == null) fill(query, uuid.toString());
            else fill(query, uuid.toString(), kit);
            try (ResultSet row = query.executeQuery()) {
                while (row.next()) {
                    fights.add(new RecentFight(row.getString("kit"), row.getInt("won") == 1,
                            row.getInt("rounds_won"), row.getInt("other_score"),
                            row.getString("opponents"), row.getLong("started")));
                }
            }
        }
        return fights;
    }

    /** minFights is how many fights a board of averages needs, so one lucky fight doesn't lead it. */
    Leaderboard leaderboard(Leaderboard.Key key, int minFights) throws SQLException {
        StatType stat = key.stat();
        String fights = " FROM fighters p JOIN fights f ON f.id = p.fight WHERE f.started >= ?"
                + (key.kit() == null ? "" : " AND f.kit = ?")
                + (stat.rankedOnly ? " AND f.ranked = 1" : "");
        String scores = switch (stat) {
            case WINS -> total("SUM(p.won)", fights);
            case LOSSES -> total("SUM(1 - p.won)", fights);
            case FIGHTS -> total("COUNT(*)", fights);
            case ROUNDS_WON -> total("SUM(p.rounds_won)", fights);
            case DEATHS -> total("SUM(p.deaths)", fights);
            case HITS -> total("SUM(p.hits)", fights);
            case COMBO -> total("MAX(p.best_combo)", fights);
            case TOTEMS -> total("SUM(p.totems)", fights);
            case KILLS -> total("SUM(p.kills)", fights);
            case DAMAGE -> total("SUM(p.dealt)", fights);
            case PLAYTIME -> total("SUM(p.played)", fights);
            case WINRATE -> average("100.0 * SUM(p.won) / COUNT(*)", fights, minFights);
            case KDR -> average("1.0 * SUM(p.kills) / MAX(1, SUM(p.deaths))", fights, minFights);
            // Every loss starts a new run, so the wins in a run are a streak
            case BEST_STREAK -> "SELECT uuid, MAX(wins) AS score FROM (" + runs(fights) + ") GROUP BY uuid";
            // SQLite takes wins from the row with the highest run, which is the latest one
            case STREAK -> "SELECT uuid, wins AS score, MAX(run) FROM (" + runs(fights) + ") GROUP BY uuid";
            case ELO, TIER -> throw new IllegalArgumentException(stat + " isn't counted from fights");
        };
        List<Leaderboard.Place> places = new ArrayList<>();
        try (PreparedStatement query = open().prepareStatement(
                "SELECT s.uuid, n.name, s.score FROM (" + scores + ") s JOIN players n ON n.uuid = s.uuid"
                        + " WHERE s.score > 0 ORDER BY s.score DESC, n.name")) {
            if (key.kit() == null) fill(query, key.period().start());
            else fill(query, key.period().start(), key.kit());
            try (ResultSet row = query.executeQuery()) {
                while (row.next()) {
                    places.add(new Leaderboard.Place(places.size() + 1,
                            UUID.fromString(row.getString("uuid")), row.getString("name"), row.getDouble("score")));
                }
            }
        }
        return new Leaderboard(key, places);
    }

    private static String total(String score, String fights) {
        return "SELECT p.uuid AS uuid, " + score + " AS score" + fights + " GROUP BY p.uuid";
    }

    private static String average(String score, String fights, int minFights) {
        return total(score, fights) + String.format(Locale.ROOT, " HAVING COUNT(*) >= %d", minFights);
    }

    private static String runs(String fights) {
        return "SELECT uuid, run, SUM(won) AS wins FROM (SELECT p.uuid AS uuid, p.won AS won,"
                + " SUM(1 - p.won) OVER (PARTITION BY p.uuid ORDER BY f.id) AS run" + fights + ") GROUP BY uuid, run";
    }

    private static void fill(PreparedStatement statement, Object... values) throws SQLException {
        for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
    }
}
