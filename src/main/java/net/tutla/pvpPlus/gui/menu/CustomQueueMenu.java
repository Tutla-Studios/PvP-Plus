package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlMenus;
import net.tutla.pvpPlus.gui.KitSelectGui;
import net.tutla.pvpPlus.gui.QueueGui;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.queue.CustomQueue;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Everyone waiting with their own kit. The actions are shared with the CTML version. */
public class CustomQueueMenu extends PagedMenu {

    private CustomQueueMenu(Player player) {
        super(player, null);
    }

    public static void show(Player player) {
        if (!PlayerKits.checkAccess(player)) return;
        if (CtmlFiles.useScreens() && CtmlMenus.openCustomQueue(player)) return;
        new CustomQueueMenu(player).open();
    }

    @Override
    protected Component title() {
        return Messages.get("gui.custom-queue.title");
    }

    @Override
    protected List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (CustomQueue.Proposal proposal : queue().getProposals()) {
            Kit kit = proposal.kit();
            boolean own = proposal.player().equals(player.getUniqueId());
            entries.add(new Entry(
                    () -> icon(kit.hasIcon() ? kit.getIcon() : new ItemStack(Material.IRON_SWORD),
                            own ? "gui.custom-queue.own" : "gui.custom-queue.proposal",
                            "player", proposal.playerName(), "kit", kit.getName(), "rounds", kit.getDefaultRounds()),
                    click -> {
                        if (click.isRightClick()) leave(() -> view(player, proposal));
                        else if (!own) queue().join(player, proposal); // starting the fight closes the menu
                    }));
        }
        return entries;
    }

    @Override
    protected void drawButtons() {
        if (queue().isWaiting(player)) {
            set(4, icon(Material.RED_DYE, "gui.custom-queue.withdraw"), click -> queue().withdraw(player));
        } else {
            set(4, icon(Material.LIME_DYE, "gui.custom-queue.propose"), click -> leave(() -> choosePropose(player)));
        }
    }

    @Override
    protected void back() {
        // Opening the queue menu leaves the queues, so don't do that to someone who is waiting
        if (queue().isWaiting(player)) leave(() -> {});
        else leave(() -> QueueGui.open(player, PvpPlus.getInstance().getQueueManager(), PvpPlus.getInstance().getKitManager()));
    }

    @Override
    protected void escaped() {
        // Just close
    }

    // -------------------------------------------------------------------------
    // Actions
    // -------------------------------------------------------------------------

    private static CustomQueue queue() {
        return PvpPlus.getInstance().getCustomQueue();
    }

    public static void view(Player player, CustomQueue.Proposal proposal) {
        new KitViewMenu(player, proposal.kit(), () -> show(player)).open();
    }

    public static void choosePropose(Player player) {
        if (!PlayerKits.checkAccess(player)) return;
        List<Kit> own = PvpPlus.getInstance().getPlayerKits().list(player).stream().filter(Kit::hasItems).toList();
        if (own.isEmpty()) {
            Messages.send(player, "error.no-own-kits");
            return;
        }
        KitSelectGui.openFrom(player, own, 0, kit -> {
            queue().propose(player, kit);
            show(player);
        });
    }
}
