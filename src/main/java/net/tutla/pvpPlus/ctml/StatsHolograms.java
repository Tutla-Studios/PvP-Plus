package net.tutla.pvpPlus.ctml;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.gui.menu.LeaderboardMenu;
import net.tutla.pvpPlus.gui.menu.StatsMenu;
import net.tutla.pvpPlus.hologram.Hologram;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsPeriod;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.WeakHashMap;

/** The leaderboard and statistics holograms. Pressing their button opens the full window. */
final class StatsHolograms {
    /** What each viewer sees now, so nothing is sent again while it stays the same. */
    private static final Map<DOMContext, Object> shown = new WeakHashMap<>();

    private StatsHolograms() {}

    static CtmlPage buildLeaderboard(Player player, Hologram hologram) {
        CtmlPage page = CtmlPage.load(CtmlPageType.LEADERBOARD_HOLOGRAM, player);
        if (page == null) return null;
        Leaderboard.Key key = key(hologram);
        page.on("open", () -> LeaderboardMenu.show(player, key));
        CtmlStats.describe(page.ctx(), key);
        CtmlStats.addPlaces(page);
        updateLeaderboard(player, page.ctx(), hologram);
        return page;
    }

    static void updateLeaderboard(Player player, DOMContext ctx, Hologram hologram) {
        manager().leaderboard(key(hologram), board -> {
            if (board == null || shown.put(ctx, board) != board) CtmlStats.showBoard(ctx, player, board);
        });
    }

    static CtmlPage buildStats(Player player) {
        CtmlPage page = CtmlPage.load(CtmlPageType.STATS_HOLOGRAM, player);
        if (page == null) return null;
        page.on("open", () -> StatsMenu.show(player, player.getUniqueId(), player.getName()));
        page.put("target", player.getName());
        CtmlStats.clearStats(page.ctx());
        updateStats(player, page.ctx());
        return page;
    }

    static void updateStats(Player player, DOMContext ctx) {
        manager().report(player.getUniqueId(), player.getName(), report -> {
            if (report != null && shown.put(ctx, report) != report) CtmlStats.showStats(ctx, report.overall());
        });
    }

    private static Leaderboard.Key key(Hologram hologram) {
        return new Leaderboard.Key(hologram.stat(), hologram.kit(), StatsPeriod.ALL);
    }

    private static StatsManager manager() {
        return PvpPlus.getInstance().getStatsManager();
    }
}
