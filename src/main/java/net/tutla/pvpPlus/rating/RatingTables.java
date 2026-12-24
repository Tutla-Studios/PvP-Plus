package net.tutla.pvpPlus.rating;

import net.tutla.pvpPlus.rating.RatingStore.HeldTier;
import net.tutla.pvpPlus.rating.RatingStore.PendingTest;
import net.tutla.pvpPlus.rating.RatingStore.Rating;
import net.tutla.pvpPlus.rating.RatingStore.Tester;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The tables of RatingStore in stats.db. Only used from the thread of StatsManager. */
final class RatingTables {

    /** Everything that was saved. */
    record Saved(Map<UUID, String> names, List<Rating> ratings, List<HeldTier> tiers,
                 List<Tester> testers, List<PendingTest> pending) {}

    private RatingTables() {}

    static Saved load(Connection db) throws SQLException {
        create(db);
        Saved saved = new Saved(new HashMap<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        try (Statement statement = db.createStatement()) {
            try (ResultSet row = statement.executeQuery("SELECT uuid, kit, elo, wins, losses FROM ratings")) {
                while (row.next()) {
                    saved.ratings().add(new Rating(uuid(row, "uuid"), row.getString("kit"),
                            row.getInt("elo"), row.getInt("wins"), row.getInt("losses")));
                }
            }
            try (ResultSet row = statement.executeQuery("SELECT uuid, kit, tier, given FROM tiers")) {
                while (row.next()) {
                    saved.tiers().add(new HeldTier(uuid(row, "uuid"), row.getString("kit"),
                            row.getString("tier"), row.getLong("given")));
                }
            }
            try (ResultSet row = statement.executeQuery("SELECT uuid, kit FROM testers")) {
                while (row.next()) saved.testers().add(new Tester(uuid(row, "uuid"), row.getString("kit")));
            }
            try (ResultSet row = statement.executeQuery("SELECT tester, uuid, kit, won, lost FROM pending_tests ORDER BY rowid")) {
                while (row.next()) {
                    saved.pending().add(new PendingTest(uuid(row, "tester"), uuid(row, "uuid"), row.getString("kit"),
                            row.getInt("won"), row.getInt("lost")));
                }
            }
            try (ResultSet row = statement.executeQuery("""
                    SELECT uuid, name FROM players WHERE uuid IN (SELECT uuid FROM ratings UNION SELECT uuid FROM tiers
                        UNION SELECT uuid FROM testers UNION SELECT uuid FROM pending_tests)""")) {
                while (row.next()) saved.names().put(uuid(row, "uuid"), row.getString("name"));
            }
        }
        return saved;
    }

    private static void create(Connection db) throws SQLException {
        try (Statement statement = db.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS ratings (
                        uuid TEXT NOT NULL,
                        kit TEXT NOT NULL COLLATE NOCASE,
                        elo INTEGER NOT NULL,
                        wins INTEGER NOT NULL,
                        losses INTEGER NOT NULL,
                        PRIMARY KEY (uuid, kit))""");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS tiers (
                        uuid TEXT NOT NULL,
                        kit TEXT NOT NULL COLLATE NOCASE,
                        tier TEXT NOT NULL,
                        given INTEGER NOT NULL,
                        PRIMARY KEY (uuid, kit))""");
            // An empty kit stands for every kit
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS testers (
                        uuid TEXT NOT NULL,
                        kit TEXT NOT NULL COLLATE NOCASE,
                        PRIMARY KEY (uuid, kit))""");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS pending_tests (
                        tester TEXT NOT NULL,
                        uuid TEXT NOT NULL,
                        kit TEXT NOT NULL COLLATE NOCASE,
                        won INTEGER NOT NULL,
                        lost INTEGER NOT NULL,
                        PRIMARY KEY (tester, uuid, kit))""");
        }
    }

    static void savePlayer(Connection db, UUID player, String name) throws SQLException {
        // Keeps when they last fought, which decides who /stats finds if a name was used twice
        run(db, """
                INSERT INTO players (uuid, name, seen) VALUES (?, ?, ?)
                ON CONFLICT (uuid) DO UPDATE SET name = excluded.name""", player.toString(), name, System.currentTimeMillis());
    }

    static void saveRating(Connection db, Rating rating) throws SQLException {
        run(db, "INSERT OR REPLACE INTO ratings (uuid, kit, elo, wins, losses) VALUES (?, ?, ?, ?, ?)",
                rating.player().toString(), rating.kit(), rating.elo(), rating.wins(), rating.losses());
    }

    /** Null stands for every player or every kit. */
    static void deleteRatings(Connection db, UUID player, String kit) throws SQLException {
        List<Object> values = new ArrayList<>();
        String sql = "DELETE FROM ratings WHERE 1 = 1";
        if (player != null) {
            sql += " AND uuid = ?";
            values.add(player.toString());
        }
        if (kit != null) {
            sql += " AND kit = ?";
            values.add(kit);
        }
        run(db, sql, values.toArray());
    }

    static void saveTier(Connection db, HeldTier tier) throws SQLException {
        run(db, "INSERT OR REPLACE INTO tiers (uuid, kit, tier, given) VALUES (?, ?, ?, ?)",
                tier.player().toString(), tier.kit(), tier.tier(), tier.given());
    }

    static void deleteTier(Connection db, UUID player, String kit) throws SQLException {
        run(db, "DELETE FROM tiers WHERE uuid = ? AND kit = ?", player.toString(), kit);
    }

    static void saveTester(Connection db, Tester tester) throws SQLException {
        run(db, "INSERT OR REPLACE INTO testers (uuid, kit) VALUES (?, ?)", tester.player().toString(), tester.kit());
    }

    static void deleteTester(Connection db, Tester tester) throws SQLException {
        run(db, "DELETE FROM testers WHERE uuid = ? AND kit = ?", tester.player().toString(), tester.kit());
    }

    static void savePending(Connection db, PendingTest test) throws SQLException {
        run(db, "INSERT OR REPLACE INTO pending_tests (tester, uuid, kit, won, lost) VALUES (?, ?, ?, ?, ?)",
                test.tester().toString(), test.player().toString(), test.kit(), test.won(), test.lost());
    }

    static void deletePending(Connection db, PendingTest test) throws SQLException {
        run(db, "DELETE FROM pending_tests WHERE tester = ? AND uuid = ? AND kit = ?",
                test.tester().toString(), test.player().toString(), test.kit());
    }

    private static UUID uuid(ResultSet row, String column) throws SQLException {
        return UUID.fromString(row.getString(column));
    }

    private static void run(Connection db, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = db.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            statement.executeUpdate();
        }
    }
}
