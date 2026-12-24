package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.Tier;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/** Who is waiting for a tier test with a kit. A tester picks who to fight. */
public class TierWaitingMenu extends PagedMenu {
    private final Kit kit;

    TierWaitingMenu(Player player, Menu parent, Kit kit) {
        super(player, parent);
        this.kit = kit;
    }

    @Override
    protected Component title() {
        return Messages.get("gui.tier-waiting.title", "kit", kit.getName());
    }

    @Override
    protected List<Entry> entries() {
        PvpPlus plugin = PvpPlus.getInstance();
        return plugin.getTierQueue().playersFor(kit.getName()).stream()
                .filter(uuid -> !uuid.equals(player.getUniqueId()))
                .map(uuid -> new Entry(
                        () -> icon(StatsMenu.head(uuid), "gui.tier-waiting.player",
                                "player", plugin.getRatingStore().name(uuid), "tier", tierName(uuid, kit.getName())),
                        click -> leave(() -> plugin.getTierManager().start(player, uuid, kit)))).toList();
    }

    @Override
    protected void drawButtons() {
        set(4, icon(Material.CLOCK, "gui.tier-waiting.refresh"), click -> redraw());
    }

    static Component tierName(UUID player, String kit) {
        Tier tier = PvpPlus.getInstance().getTierManager().tier(player, kit);
        return tier == null ? Messages.get("tier.untested") : tier.display();
    }
}
