package net.tutla.pvpPlus.ctml;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.paper.CraftytmlPaper;
import net.tutla.craftytml.paper.render.CTMLHologram;
import net.tutla.craftytml.paper.render.CTMLWindow;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.gui.QueueGui;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.queue.QueueManager;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Shows the queue holograms. Only call this when CtmlFiles.isInstalled(). */
public final class CtmlHolograms {
    private static final String PREFIX = "pvpplus-";
    private static final CTMLHologram.Settings SETTINGS = CTMLHologram.Settings.DEFAULT
            .withPerPlayer(true)
            .withFrame(new CTMLWindow.Frame(200, 180, 0.012, 2.5));

    private static final Map<UUID, String> selected = new HashMap<>(); // player -> kit name

    private CtmlHolograms() {}

    public static void spawn(String id, Location at) {
        CraftytmlPaper.holograms().spawn(PREFIX + id, at, CtmlHolograms::build, SETTINGS);
    }

    public static void remove(String id) {
        CraftytmlPaper.holograms().remove(PREFIX + id);
    }

    public static void update(String id) {
        CTMLHologram hologram = CraftytmlPaper.holograms().get(PREFIX + id);
        if (hologram == null) return;
        List<Kit> kits = kits();
        for (CTMLHologram.View view : hologram.views()) {
            if (view.viewer() != null) show(view.viewer(), view.context(), kits);
        }
    }

    public static void forget(Player player) {
        selected.remove(player.getUniqueId());
    }

    /** Changes when the rows have to be built again. */
    public static List<String> describeKits() {
        return kits().stream()
                .map(kit -> kit.getName() + "|" + CtmlMenus.icon(kit) + "|" + kit.getDefaultRounds())
                .toList();
    }

    private static List<Kit> kits() {
        return CtmlMenus.sortedKits(PvpPlus.getInstance().getKitManager());
    }

    private static CTMLHologram.Content build(Player player) {
        CtmlPage page = CtmlPage.load(CtmlPageType.HOLOGRAM, player);
        if (page == null) return null;

        QueueManager queueManager = PvpPlus.getInstance().getQueueManager();
        List<Kit> kits = kits();
        show(player, page.ctx(), kits);
        CtmlMenus.addKits(page, kits, queueManager, kit -> {
            selected.put(player.getUniqueId(), kit.getName());
            show(player, page.ctx(), kits);
        });
        page.on("join", () -> {
            Kit kit = selectedKit(player, kits);
            if (queueManager.isInQueue(player)) queueManager.leaveQueue(player);
            else if (kit != null) QueueGui.join(player, kit, queueManager);
            show(player, page.ctx(), kits);
        });
        return new CTMLHologram.Content(page.tree(), page.ctx());
    }

    private static Kit selectedKit(Player player, List<Kit> kits) {
        String name = selected.get(player.getUniqueId());
        for (Kit kit : kits) {
            if (kit.getName().equals(name)) return kit;
        }
        return kits.isEmpty() ? null : kits.getFirst();
    }

    private static void show(Player player, DOMContext ctx, List<Kit> kits) {
        QueueManager queueManager = PvpPlus.getInstance().getQueueManager();
        Kit current = selectedKit(player, kits);
        for (int i = 0; i < kits.size(); i++) {
            Kit kit = kits.get(i);
            String row = "kit." + i + ".";
            ctx.putVariable(row + "waiting", queueManager.getQueueSize(kit.getName()));
            ctx.putVariable(row + "show-selected", kit == current ? "" : "hidden");
        }
        ctx.putVariable("selected.name", current != null ? current.getName() : Messages.getPlain("ctml.no-kit"));
        ctx.putVariable("selected.icon", CtmlMenus.icon(current));
        ctx.putVariable("join-label", Messages.getPlain(
                queueManager.isInQueue(player) ? "ctml.leave-queue" : "ctml.join-queue"));
    }
}
