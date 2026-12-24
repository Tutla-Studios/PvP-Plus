package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.gui.QueueGui;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.queue.TierQueue;
import net.tutla.pvpPlus.rating.TierManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Comparator;
import java.util.List;

/** The kits to get a tier for. Testers can also see who is waiting for them. */
public class TierTestMenu extends PagedMenu {

    public TierTestMenu(Player player) {
        super(player, null);
    }

    @Override
    protected Component title() {
        return Messages.get("gui.tier-test.title");
    }

    @Override
    protected List<Entry> entries() {
        return PvpPlus.getInstance().getKitManager().getServerKits().stream()
                .sorted(Comparator.comparing(Kit::getName))
                .map(kit -> new Entry(() -> kitIcon(kit), click -> {
                    if (click.isRightClick() && tiers().isTester(player, kit.getName())) {
                        new TierWaitingMenu(player, this, kit).open();
                    } else {
                        toggle(kit);
                        redraw();
                    }
                })).toList();
    }

    private ItemStack kitIcon(Kit kit) {
        String name = kit.getName();
        ItemStack icon = icon(StatsMenu.kitIcon(name), "gui.tier-test.kit",
                "kit", name, "count", queue().getQueueSize(name), "rounds", kit.getDefaultRounds(),
                "tier", TierWaitingMenu.tierName(player.getUniqueId(), name));
        boolean waiting = name.equals(queue().getQueuedKit(player));
        icon = withHint(icon, waiting, waiting ? "gui.tier-test.leave-hint" : "gui.tier-test.join-hint");
        return tiers().isTester(player, name) ? withHint(icon, waiting, "gui.tier-test.tester-hint") : icon;
    }

    private void toggle(Kit kit) {
        String queued = queue().getQueuedKit(player);
        if (queued != null) queue().leaveQueue(player);
        if (kit.getName().equals(queued)) return;
        if (QueueGui.join(player, kit, queue())) tiers().announceWaiting(player, kit);
    }

    @Override
    protected void drawButtons() {
        int pending = tiers().pending(player).size();
        if (pending > 0) {
            set(4, icon(Material.WRITABLE_BOOK, "gui.tier-test.pending", "count", pending),
                    click -> new TierPendingMenu(player, this).open());
        }
    }

    private static TierManager tiers() {
        return PvpPlus.getInstance().getTierManager();
    }

    private static TierQueue queue() {
        return PvpPlus.getInstance().getTierQueue();
    }
}
