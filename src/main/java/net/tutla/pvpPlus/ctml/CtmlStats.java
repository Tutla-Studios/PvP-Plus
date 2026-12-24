package net.tutla.pvpPlus.ctml;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.gui.menu.LeaderboardMenu;
import net.tutla.pvpPlus.gui.menu.StatsKitMenu;
import net.tutla.pvpPlus.gui.menu.StatsMenu;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.League;
import net.tutla.pvpPlus.rating.RankedManager;
import net.tutla.pvpPlus.rating.Tier;
import net.tutla.pvpPlus.rating.TierManager;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.LeaderboardOptions;
import net.tutla.pvpPlus.stats.PlayerStats;
import net.tutla.pvpPlus.stats.RecentFight;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsReport;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * The statistics and leaderboards as CTML windows. Only call these when CtmlFiles.isInstalled().
 * The open methods return false if there is nothing to show, like in CtmlMenus.
 */
public final class CtmlStats {
    private CtmlStats() {}

    public static boolean openStats(Player player, StatsReport report) {
        CtmlPage page = CtmlPage.load(CtmlPageType.STATS, player);
        if (page == null) return false;
        page.put("target", report.name());
        showStats(page.ctx(), report, null);
        List<PlayerStats> kits = report.kits();
        for (int i = 0; i < kits.size(); i++) {
            PlayerStats stats = kits.get(i);
            String row = "kit." + i + ".";
            stats.describe().forEach((name, value) -> page.put(row + name, value));
            page.put(row + "name", StatsManager.kitName(stats.kit));
            page.put(row + "icon", icon(stats.kit));
            page.put(row + "select", "select." + i);
            page.on("select." + i, () -> StatsKitMenu.show(player, report, stats.kit));
        }
        page.addRows(kits.size());
        page.on("recent", () -> StatsKitMenu.show(player, report, null));
        page.on("leaderboard", () -> LeaderboardMenu.showDefault(player));
        CtmlMenus.open(player, CtmlPageType.STATS, page);
        return true;
    }

    public static boolean openStatsKit(Player player, StatsReport report, String kit, List<RecentFight> fights) {
        CtmlPage page = CtmlPage.load(CtmlPageType.STATS_KIT, player);
        if (page == null) return false;
        page.put("target", report.name());
        page.put("kit", StatsManager.kitName(kit));
        showStats(page.ctx(), report, kit);
        for (int i = 0; i < fights.size(); i++) {
            RecentFight fight = fights.get(i);
            String row = "fight." + i + ".";
            page.put(row + "kit", StatsManager.kitName(fight.kit()));
            page.put(row + "icon", icon(fight.kit()));
            page.put(row + "result", fight.result());
            page.put(row + "score", fight.score() + "-" + fight.otherScore());
            page.put(row + "opponents", fight.opponents());
            page.put(row + "age", fight.age());
            page.put(row + "show-won", fight.won() ? "" : "hidden");
            page.put(row + "show-lost", fight.won() ? "hidden" : "");
        }
        page.addRows(fights.size());
        page.on("back", () -> StatsMenu.show(player, report));
        CtmlMenus.open(player, CtmlPageType.STATS_KIT, page);
        return true;
    }

    public static boolean openLeaderboard(Player player, Leaderboard.Key key) {
        CtmlPage page = CtmlPage.load(CtmlPageType.LEADERBOARD, player);
        if (page == null) return false;
        BoardWindow window = new BoardWindow(player, page, key);
        page.on("stat-next", () -> window.change(LeaderboardMenu.nextStat(window.key, 1)));
        page.on("stat-previous", () -> window.change(LeaderboardMenu.nextStat(window.key, -1)));
        page.on("kit-next", () -> window.change(LeaderboardMenu.nextKit(window.key, 1)));
        page.on("kit-previous", () -> window.change(LeaderboardMenu.nextKit(window.key, -1)));
        page.on("period", () -> window.change(LeaderboardMenu.nextPeriod(window.key, 1)));
        page.on("my-stats", () -> StatsMenu.show(player, player.getUniqueId(), player.getName()));
        for (int i = 0; i < window.places; i++) {
            int index = i;
            page.put("place." + i + ".select", "select." + i);
            page.on("select." + i, () -> window.select(index));
        }
        addPlaces(page, window.places);
        window.change(key);
        CtmlMenus.open(player, CtmlPageType.LEADERBOARD, page);
        return true;
    }

    /** The leaderboard window stays open while the board in it is switched. */
    private static final class BoardWindow {
        private final Player player;
        private final CtmlPage page;
        private Leaderboard.Key key;
        private Leaderboard board;
        private final int places = LeaderboardOptions.places();

        BoardWindow(Player player, CtmlPage page, Leaderboard.Key key) {
            this.player = player;
            this.page = page;
            this.key = key;
        }

        void change(Leaderboard.Key to) {
            key = to;
            board = null;
            describe(page.ctx(), to);
            clearBoard(page.ctx(), places);
            PvpPlus.getInstance().getStatsManager().leaderboard(to, loaded -> {
                if (!to.equals(key)) return; // switched again in the meantime
                board = loaded;
                showBoard(page.ctx(), player, loaded, places);
            });
        }

        void select(int index) {
            if (board == null || index >= board.top(places).size() || !StatsManager.isEnabled()) return;
            Leaderboard.Place place = board.top(places).get(index);
            StatsMenu.show(player, place.uuid(), place.name());
        }
    }

    // -------------------------------------------------------------------------
    // Shared with the holograms
    // -------------------------------------------------------------------------

    static void describe(DOMContext ctx, Leaderboard.Key key) {
        ctx.putVariable("stat", key.stat().displayName());
        ctx.putVariable("kit", StatsManager.kitName(key.kit()));
        ctx.putVariable("period", key.period().displayName());
    }

    /** Adds a fixed number of rows. The ones that aren't needed are hidden, so a board can change while it is open. */
    static void addPlaces(CtmlPage page, int places) {
        clearBoard(page.ctx(), places);
        page.addRows(places);
    }

    static void clearBoard(DOMContext ctx, int places) {
        for (int i = 0; i < places; i++) showPlace(ctx, i, null, "", false);
        ctx.putVariable("status", Messages.getPlain("ctml.loading"));
        ctx.putVariable("show-status", "");
        ctx.putVariable("own-rank", "-");
        ctx.putVariable("own-value", "-");
    }

    /** The board is null if it could not be read. */
    static void showBoard(DOMContext ctx, Player viewer, Leaderboard board, int places) {
        List<Leaderboard.Place> top = board == null ? List.of() : board.top(places);
        for (int i = 0; i < places; i++) {
            Leaderboard.Place place = i < top.size() ? top.get(i) : null;
            showPlace(ctx, i, place, place == null ? "" : board.describe(place),
                    place != null && place.uuid().equals(viewer.getUniqueId()));
        }
        ctx.putVariable("status", Messages.getPlain(board == null ? "ctml.stats-failed" : "ctml.nobody-ranked"));
        ctx.putVariable("show-status", top.isEmpty() ? "" : "hidden");
        Leaderboard.Place own = board == null ? null : board.of(viewer.getUniqueId());
        ctx.putVariable("own-rank", own == null ? "-" : "#" + own.rank());
        ctx.putVariable("own-value", own == null ? "-" : board.describe(own));
    }

    private static void showPlace(DOMContext ctx, int index, Leaderboard.Place place, String value, boolean own) {
        String row = "place." + index + ".";
        ctx.putVariable(row + "rank", place == null ? "" : "#" + place.rank());
        ctx.putVariable(row + "name", place == null ? "" : place.name());
        ctx.putVariable(row + "value", value);
        ctx.putVariable(row + "show", place == null ? "hidden" : "");
        ctx.putVariable(row + "show-own", own ? "" : "hidden");
    }

    static void clearStats(DOMContext ctx) {
        PlayerStats.EMPTY.describe().keySet().forEach(name -> ctx.putVariable("stats." + name, "-"));
        showRating(ctx, null, null);
    }

    /** The kit is null for all kits. */
    static void showStats(DOMContext ctx, StatsReport report, String kit) {
        report.of(kit).describe().forEach((name, value) -> ctx.putVariable("stats." + name, value));
        showRating(ctx, report.uuid(), kit);
    }

    /** The player is null while nothing is known yet. */
    private static void showRating(DOMContext ctx, UUID player, String kit) {
        PvpPlus plugin = PvpPlus.getInstance();
        boolean ranked = RankedManager.isEnabled();
        boolean tiers = TierManager.isEnabled();
        Integer elo = ranked && player != null ? plugin.getRankedManager().elo(player, kit) : null;
        League.Step league = elo == null ? null : plugin.getRankedManager().league(elo, kit);
        Tier tier = tiers && player != null && kit != null ? plugin.getTierManager().tier(player, kit) : null;
        ctx.putVariable("stats.elo", elo == null ? "-" : elo);
        ctx.putVariable("stats.league", league == null ? "" : league.name());
        ctx.putVariable("stats.tier", tier == null ? "-" : tier.name());
        ctx.putVariable("show-elo", ranked ? "" : "hidden");
        ctx.putVariable("show-tier", tiers && kit != null ? "" : "hidden");
    }

    private static String icon(String kit) {
        return StatsManager.CUSTOM_KIT.equals(kit) ? "minecraft:crafting_table" : CtmlMenus.icon(StatsManager.findKit(kit));
    }
}
