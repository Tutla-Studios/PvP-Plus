package net.tutla.pvpPlus.ctml;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.paper.CraftytmlPaper;
import net.tutla.craftytml.paper.render.CTMLHologram;
import net.tutla.craftytml.paper.render.CTMLWindow;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.hologram.Hologram;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;

/** Shows the holograms. Only call this when CtmlFiles.isInstalled(). */
public final class CtmlHolograms {
    private static final String PREFIX = "pvpplus-";
    private static final CTMLHologram.Settings SETTINGS = CTMLHologram.Settings.DEFAULT
            .withPerPlayer(true)
            .withFrame(new CTMLWindow.Frame(200, 180, 0.012, 2.5));

    private CtmlHolograms() {}

    public static void spawn(String id, Hologram hologram, Location at) {
        CraftytmlPaper.holograms().spawn(PREFIX + id, at, player -> build(player, hologram), SETTINGS);
    }

    public static void remove(String id) {
        CraftytmlPaper.holograms().remove(PREFIX + id);
    }

    public static void update(String id, Hologram hologram) {
        CTMLHologram shown = CraftytmlPaper.holograms().get(PREFIX + id);
        if (shown == null) return;
        for (CTMLHologram.View view : shown.views()) {
            if (view.viewer() != null) update(view.viewer(), view.context(), hologram);
        }
    }

    public static void forget(Player player) {
        QueueHologram.forget(player);
    }

    /** Changes when the rows of the queue holograms have to be built again. */
    public static List<String> describeKits() {
        return QueueHologram.describeKits();
    }

    private static CTMLHologram.Content build(Player player, Hologram hologram) {
        CtmlPage page = switch (hologram.template()) {
            case QUEUE -> QueueHologram.build(player, PvpPlus.getInstance().getQueueManager());
            case RANKED -> QueueHologram.build(player, PvpPlus.getInstance().getRankedQueue());
            case LEADERBOARD -> StatsHolograms.buildLeaderboard(player, hologram);
            case STATS -> StatsHolograms.buildStats(player);
        };
        return page == null ? null : new CTMLHologram.Content(page.tree(), page.ctx());
    }

    private static void update(Player player, DOMContext ctx, Hologram hologram) {
        switch (hologram.template()) {
            case QUEUE -> QueueHologram.update(player, ctx, PvpPlus.getInstance().getQueueManager());
            case RANKED -> QueueHologram.update(player, ctx, PvpPlus.getInstance().getRankedQueue());
            case LEADERBOARD -> StatsHolograms.updateLeaderboard(player, ctx, hologram);
            case STATS -> StatsHolograms.updateStats(player, ctx);
        }
    }
}
