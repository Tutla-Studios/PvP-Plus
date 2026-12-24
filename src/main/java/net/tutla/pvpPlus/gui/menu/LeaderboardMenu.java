package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlStats;
import net.tutla.pvpPlus.gui.GuiManager;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.LeaderboardOptions;
import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsPeriod;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/** The best players. The stat, kit and period can be switched. */
public class LeaderboardMenu extends Menu {
    private static final int FIRST_SLOT = 9; // with more than ten places, they fill the rows from here
    private static final int[] PLACES = {20, 21, 22, 23, 24, 29, 30, 31, 32, 33};

    private Leaderboard.Key key;
    private Leaderboard board;
    private boolean loaded;

    private LeaderboardMenu(Player player, Leaderboard.Key key) {
        super(player, null);
        load(key);
    }

    public static void show(Player player, Leaderboard.Key key) {
        if (!key.stat().checkAccess(player)) return;
        if (CtmlFiles.useScreens() && CtmlStats.openLeaderboard(player, key)) return;
        new LeaderboardMenu(player, key).open();
    }

    /** Opens the board that the config says to start with. */
    public static void showDefault(Player player) {
        Leaderboard.Key key = LeaderboardOptions.defaultKey();
        if (key == null) Messages.send(player, "error.stats-disabled");
        else show(player, key);
    }

    private void load(Leaderboard.Key to) {
        key = to;
        board = null;
        loaded = false;
        PvpPlus.getInstance().getStatsManager().leaderboard(to, result -> {
            if (!to.equals(key)) return; // switched again in the meantime
            board = result;
            loaded = true;
            if (GuiManager.isOpen(player, this)) redraw();
        });
    }

    private void change(Leaderboard.Key to) {
        load(to);
        redraw();
    }

    @Override
    protected Component title() {
        return Messages.get("gui.leaderboard.title");
    }

    @Override
    protected void draw() {
        String stat = key.stat().displayName();
        String kit = StatsManager.kitName(key.kit());
        String period = key.period().displayName();
        set(4, icon(Material.GOLDEN_SWORD, "gui.leaderboard.info", "stat", stat, "kit", kit, "period", period), null);

        List<Leaderboard.Place> top = board == null ? List.of() : board.top(LeaderboardOptions.places());
        for (int i = 0; i < top.size(); i++) {
            Leaderboard.Place place = top.get(i);
            set(top.size() <= PLACES.length ? PLACES[i] : FIRST_SLOT + i, icon(StatsMenu.head(place.uuid()), "gui.leaderboard.place",
                    "rank", place.rank(), "player", place.name(), "stat", stat, "value", board.describe(place)),
                    !StatsManager.isEnabled() ? null
                            : click -> leave(() -> StatsMenu.show(player, place.uuid(), place.name())));
        }
        if (top.isEmpty()) {
            String status = !loaded ? "ctml.loading" : board == null ? "ctml.stats-failed" : "ctml.nobody-ranked";
            set(22, icon(Material.GRAY_DYE, "gui.leaderboard.status", "status", Messages.getPlain(status)), null);
        }
        Leaderboard.Place own = board == null ? null : board.of(player.getUniqueId());
        if (own != null) {
            set(40, icon(StatsMenu.head(player.getUniqueId()), "gui.leaderboard.own",
                    "rank", own.rank(), "stat", stat, "value", board.describe(own)), null);
        } else if (loaded && board != null) {
            set(40, icon(Material.GRAY_DYE, "gui.leaderboard.unranked"), null);
        }

        set(45, icon(Material.COMPASS, "gui.leaderboard.stat", "stat", stat),
                click -> change(nextStat(key, click.isRightClick() ? -1 : 1)));
        set(46, icon(Material.IRON_SWORD, "gui.leaderboard.kit", "kit", kit),
                click -> change(nextKit(key, click.isRightClick() ? -1 : 1)));
        set(47, icon(Material.CLOCK, "gui.leaderboard.period", "period", period),
                click -> change(nextPeriod(key, click.isRightClick() ? -1 : 1)));
        set(49, icon(Material.BARRIER, "gui.close"), click -> back());
        if (StatsManager.isEnabled()) set(53, icon(Material.BOOK, "gui.leaderboard.my-stats"),
                click -> leave(() -> StatsMenu.show(player, player.getUniqueId(), player.getName())));
    }

    @Override
    protected void escaped() {
        // Just close
    }

    // -------------------------------------------------------------------------
    // Switching, shared with the CTML version
    // -------------------------------------------------------------------------

    public static Leaderboard.Key nextStat(Leaderboard.Key key, int by) {
        StatType stat = step(LeaderboardOptions.stats(), key.stat(), by);
        List<StatsPeriod> periods = LeaderboardOptions.periods(stat);
        return new Leaderboard.Key(stat, key.kit(), periods.contains(key.period()) ? key.period() : periods.getFirst());
    }

    public static Leaderboard.Key nextKit(Leaderboard.Key key, int by) {
        return new Leaderboard.Key(key.stat(), step(LeaderboardOptions.kits(key.stat()), key.kit(), by), key.period());
    }

    public static Leaderboard.Key nextPeriod(Leaderboard.Key key, int by) {
        return new Leaderboard.Key(key.stat(), key.kit(), step(LeaderboardOptions.periods(key.stat()), key.period(), by));
    }

    /** The choice after or before the current one, which may not be on offer itself. */
    private static <T> T step(List<T> choices, T current, int by) {
        if (choices.isEmpty()) return current;
        int index = choices.indexOf(current);
        return index < 0 ? choices.getFirst() : choices.get(Math.floorMod(index + by, choices.size()));
    }
}
