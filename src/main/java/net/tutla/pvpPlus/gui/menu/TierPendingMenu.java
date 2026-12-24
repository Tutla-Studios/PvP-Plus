package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.entity.Player;

import java.util.List;

/** The finished tests a tester hasn't chosen a tier for yet. */
public class TierPendingMenu extends PagedMenu {

    public TierPendingMenu(Player player, Menu parent) {
        super(player, parent);
    }

    @Override
    protected Component title() {
        return Messages.get("gui.tier-pending.title");
    }

    @Override
    protected List<Entry> entries() {
        PvpPlus plugin = PvpPlus.getInstance();
        return plugin.getTierManager().pending(player).stream().map(test -> new Entry(
                () -> icon(StatsMenu.head(test.player()), "gui.tier-pending.test",
                        "player", plugin.getRatingStore().name(test.player()), "kit", test.kit(),
                        "won", test.won(), "lost", test.lost()),
                click -> new TierGiveMenu(player, this, test).open())).toList();
    }

    @Override
    protected void drawButtons() {}
}
