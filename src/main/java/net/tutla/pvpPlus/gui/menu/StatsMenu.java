package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlStats;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.RankedManager;
import net.tutla.pvpPlus.rating.Tier;
import net.tutla.pvpPlus.rating.TierManager;
import net.tutla.pvpPlus.stats.PlayerStats;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsReport;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.UUID;

/** Someone's statistics: the totals at the top and an entry for each kit. */
public class StatsMenu extends PagedMenu {
    private final StatsReport report;

    private StatsMenu(Player player, StatsReport report) {
        super(player, null);
        this.report = report;
    }

    /** Opens a moment later, when the statistics are loaded. */
    public static void show(Player player, UUID target, String name) {
        if (!StatsManager.checkAccess(player)) return;
        PvpPlus.getInstance().getStatsManager().report(target, name, report -> {
            if (!player.isOnline()) return;
            if (report == null) Messages.send(player, "error.stats-failed");
            else show(player, report);
        });
    }

    public static void show(Player player, StatsReport report) {
        if (CtmlFiles.useScreens() && CtmlStats.openStats(player, report)) return;
        new StatsMenu(player, report).open();
    }

    @Override
    protected Component title() {
        return Messages.get("gui.stats.title", "player", report.name());
    }

    @Override
    protected List<Entry> entries() {
        return report.kits().stream().map(stats -> new Entry(
                () -> withRating(icon(kitIcon(stats.kit), "gui.stats.kit",
                        stats.placeholders("kit", StatsManager.kitName(stats.kit))), report.uuid(), stats.kit),
                click -> leave(() -> StatsKitMenu.show(player, report, stats.kit)))).toList();
    }

    @Override
    protected void drawButtons() {
        PlayerStats overall = report.overall();
        set(4, withRating(icon(head(report.uuid()), "gui.stats.overall",
                overall.placeholders("player", report.name())), report.uuid(), null), null);
        set(47, icon(Material.CLOCK, "gui.stats.recent"), click -> leave(() -> StatsKitMenu.show(player, report, null)));
        set(51, icon(Material.GOLDEN_SWORD, "gui.stats.leaderboard"),
                click -> leave(() -> LeaderboardMenu.showDefault(player)));
    }

    // -------------------------------------------------------------------------
    // Icons
    // -------------------------------------------------------------------------

    /** Adds the Elo and tier below the statistics, if the player has any. The kit is null for all kits. */
    static ItemStack withRating(ItemStack icon, UUID player, String kit) {
        PvpPlus plugin = PvpPlus.getInstance();
        Integer elo = RankedManager.isEnabled() ? plugin.getRankedManager().elo(player, kit) : null;
        if (elo != null) {
            icon = withHint(icon, false, "gui.stats.elo", "elo", plugin.getRankedManager().describe(elo, kit));
        }
        Tier tier = kit != null && TierManager.isEnabled() ? plugin.getTierManager().tier(player, kit) : null;
        return tier == null ? icon : withHint(icon, false, "gui.stats.tier", "tier", tier.display());
    }

    static ItemStack head(UUID uuid) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(Bukkit.getOfflinePlayer(uuid)));
        return head;
    }

    static ItemStack kitIcon(String name) {
        if (StatsManager.CUSTOM_KIT.equals(name)) return new ItemStack(Material.CRAFTING_TABLE);
        Kit kit = StatsManager.findKit(name);
        return kit != null && kit.hasIcon() ? kit.getIcon() : new ItemStack(Material.IRON_SWORD);
    }
}
