package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.RatingStore.PendingTest;
import net.tutla.pvpPlus.rating.Tier;
import net.tutla.pvpPlus.rating.TierManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/** A tester chooses the tier for someone they fought. Closing it leaves the test for later. */
public class TierGiveMenu extends PagedMenu {
    private final PendingTest test;

    public TierGiveMenu(Player player, Menu parent, PendingTest test) {
        super(player, parent);
        this.test = test;
    }

    @Override
    protected Component title() {
        return Messages.get("gui.tier-give.title", "player", name());
    }

    private String name() {
        return PvpPlus.getInstance().getRatingStore().name(test.player());
    }

    private static TierManager tiers() {
        return PvpPlus.getInstance().getTierManager();
    }

    @Override
    protected List<Entry> entries() {
        return tiers().givable(player.getUniqueId(), test.kit()).reversed().stream().map(tier -> new Entry(
                () -> icon(Material.NAME_TAG, "gui.tier-give.tier", "tier", tier.display()),
                click -> decide(tier))).toList();
    }

    @Override
    protected void drawButtons() {
        set(4, icon(StatsMenu.head(test.player()), "gui.tier-give.info", "player", name(), "kit", test.kit(),
                "won", test.won(), "lost", test.lost(),
                "tier", TierWaitingMenu.tierName(test.player(), test.kit())), null);
        set(51, icon(Material.RED_DYE, "gui.tier-give.none"), click -> decide(null));
    }

    private void decide(Tier tier) {
        tiers().decide(player, test, tier);
        back();
    }
}
