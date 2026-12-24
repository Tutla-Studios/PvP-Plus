package net.tutla.pvpPlus.ctml;

import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.gui.QueueGui;
import net.tutla.pvpPlus.gui.menu.KitViewMenu;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.queue.QueueManager;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Lists the kits, and lets players join or leave the normal or ranked queue. */
final class QueueHologram {
    private static final Map<UUID, String> selected = new HashMap<>(); // player -> kit name

    private QueueHologram() {}

    static void update(Player player, DOMContext ctx, QueueManager queueManager) {
        show(player, ctx, kits(), queueManager);
    }

    static void forget(Player player) {
        selected.remove(player.getUniqueId());
    }

    /** Changes when the rows have to be built again. */
    static List<String> describeKits() {
        List<String> description = new ArrayList<>();
        for (Kit kit : kits()) {
            description.add(kit.getName() + "|" + CtmlMenus.icon(kit) + "|" + kit.getDefaultRounds());
        }
        if (PlayerKits.isEnabled()) description.add("custom kits");
        return description;
    }

    private static List<Kit> kits() {
        return CtmlMenus.sortedKits(PvpPlus.getInstance().getKitManager());
    }

    private static boolean isRanked(QueueManager queueManager) {
        return queueManager == PvpPlus.getInstance().getRankedQueue();
    }

    static CtmlPage build(Player player, QueueManager queueManager) {
        CtmlPage page = CtmlPage.load(
                isRanked(queueManager) ? CtmlPageType.RANKED_HOLOGRAM : CtmlPageType.HOLOGRAM, player);
        if (page == null) return null;

        List<Kit> kits = kits();
        show(player, page.ctx(), kits, queueManager);
        List<CtmlMenus.KitRow> rows = new ArrayList<>();
        for (Kit kit : kits) {
            rows.add(new CtmlMenus.KitRow(kit, queueManager.getQueueSize(kit.getName()), () -> {
                selected.put(player.getUniqueId(), kit.getName());
                show(player, page.ctx(), kits, queueManager);
            }, () -> new KitViewMenu(player, kit, null).open(),
                    CtmlMenus.rating(player, kit, queueManager)));
        }
        if (PlayerKits.isEnabled() && !isRanked(queueManager)) rows.add(CtmlMenus.customRow(player));
        CtmlMenus.addKits(page, rows);
        page.on("join", () -> {
            Kit kit = selectedKit(player, kits);
            if (queueManager.isInQueue(player)) queueManager.leaveQueue(player);
            else if (kit != null) QueueGui.join(player, kit, queueManager);
            show(player, page.ctx(), kits, queueManager);
        });
        return page;
    }

    private static Kit selectedKit(Player player, List<Kit> kits) {
        String name = selected.get(player.getUniqueId());
        for (Kit kit : kits) {
            if (kit.getName().equals(name)) return kit;
        }
        return kits.isEmpty() ? null : kits.getFirst();
    }

    private static void show(Player player, DOMContext ctx, List<Kit> kits, QueueManager queueManager) {
        Kit current = selectedKit(player, kits);
        for (int i = 0; i < kits.size(); i++) {
            Kit kit = kits.get(i);
            String row = "kit." + i + ".";
            ctx.putVariable(row + "waiting", queueManager.getQueueSize(kit.getName()));
            ctx.putVariable(row + "rating", CtmlMenus.rating(player, kit, queueManager));
            ctx.putVariable(row + "show-selected", kit == current ? "" : "hidden");
        }
        String custom = "kit." + kits.size() + "."; // the custom queue's row, if there is one
        ctx.putVariable(custom + "waiting", PvpPlus.getInstance().getCustomQueue().size());
        ctx.putVariable(custom + "show-selected", "hidden");
        ctx.putVariable("selected.name", current != null ? current.getName() : Messages.getPlain("ctml.no-kit"));
        ctx.putVariable("selected.icon", CtmlMenus.icon(current));
        ctx.putVariable("selected.rating", current == null ? "" : CtmlMenus.rating(player, current, queueManager));
        ctx.putVariable("join-label", Messages.getPlain(
                queueManager.isInQueue(player) ? "ctml.leave-queue" : "ctml.join-queue"));
    }
}
