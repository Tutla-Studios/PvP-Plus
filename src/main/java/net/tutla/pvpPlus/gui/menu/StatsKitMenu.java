package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlStats;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.stats.RecentFight;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsReport;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.UUID;

/** Someone's statistics and last fights with one kit, or with all kits if the kit is null. */
public class StatsKitMenu extends PagedMenu {
    private final StatsReport report;
    private final String kit;
    private final List<RecentFight> fights;

    private StatsKitMenu(Player player, StatsReport report, String kit, List<RecentFight> fights) {
        super(player, null);
        this.report = report;
        this.kit = kit;
        this.fights = fights;
    }

    public static void show(Player player, UUID target, String name, String kit) {
        if (!StatsManager.checkAccess(player)) return;
        PvpPlus.getInstance().getStatsManager().report(target, name, report -> {
            if (!player.isOnline()) return;
            if (report == null) Messages.send(player, "error.stats-failed");
            else show(player, report, kit);
        });
    }

    public static void show(Player player, StatsReport report, String kit) {
        PvpPlus.getInstance().getStatsManager().recent(report.uuid(), kit, fights -> {
            if (!player.isOnline()) return;
            if (fights == null) {
                Messages.send(player, "error.stats-failed");
                return;
            }
            if (CtmlFiles.useScreens() && CtmlStats.openStatsKit(player, report, kit, fights)) return;
            new StatsKitMenu(player, report, kit, fights).open();
        });
    }

    @Override
    protected Component title() {
        return Messages.get("gui.stats.kit-title", "player", report.name(), "kit", StatsManager.kitName(kit));
    }

    @Override
    protected List<Entry> entries() {
        return fights.stream().map(fight -> new Entry(
                () -> icon(StatsMenu.kitIcon(fight.kit()), fight.won() ? "gui.stats.fight-won" : "gui.stats.fight-lost",
                        "opponents", fight.opponents(), "kit", StatsManager.kitName(fight.kit()),
                        "score", fight.score(), "other-score", fight.otherScore(), "age", fight.age()),
                null)).toList();
    }

    @Override
    protected void drawButtons() {
        Object[] stats = report.of(kit).placeholders("player", report.name(), "kit", StatsManager.kitName(kit));
        ItemStack icon = kit == null
                ? icon(StatsMenu.head(report.uuid()), "gui.stats.overall", stats)
                : icon(StatsMenu.kitIcon(kit), "gui.stats.kit-details", stats);
        set(4, StatsMenu.withRating(icon, report.uuid(), kit), null);
    }

    @Override
    protected void back() {
        leave(() -> StatsMenu.show(player, report));
    }

    @Override
    protected void escaped() {
        // Just close
    }
}
