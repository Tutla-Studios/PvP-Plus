package net.tutla.pvpPlus.rating;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.fight.FightTeam;
import net.tutla.pvpPlus.fight.FightType;
import net.tutla.pvpPlus.gui.GuiManager;
import net.tutla.pvpPlus.gui.menu.TierGiveMenu;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.RatingStore.HeldTier;
import net.tutla.pvpPlus.rating.RatingStore.PendingTest;
import net.tutla.pvpPlus.rating.RatingStore.Target;
import net.tutla.pvpPlus.rating.RatingStore.Tester;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsPeriod;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Tiers that players get by fighting a tier tester. */
public final class TierManager {
    /** The fight ends 4 seconds after it is decided, which closes every menu. */
    private static final long MENU_DELAY_TICKS = 100;

    private final RatingStore store;
    private final FightManager fightManager;
    private final ArenaManager arenaManager;
    private final Map<String, Leaderboard> boards = new HashMap<>();
    private List<Tier> tiers = List.of();

    public TierManager(RatingStore store, FightManager fightManager, ArenaManager arenaManager) {
        this.store = store;
        this.fightManager = fightManager;
        this.arenaManager = arenaManager;
    }

    public static boolean isEnabled() {
        return PvpPlus.getInstance().getPluginConfig().getBoolean(ConfigSetting.TIERS);
    }

    /** Tells the player if tiers are turned off or not loaded yet. */
    public static boolean checkAccess(Player player) {
        if (isEnabled()) return PvpPlus.getInstance().getRatingStore().checkReady(player);
        Messages.send(player, "error.tiers-disabled");
        return false;
    }

    /** Reads the tiers from the config again. */
    public void reload() {
        PvpPlus plugin = PvpPlus.getInstance();
        tiers = Tier.readAll(plugin.getPluginConfig().getMapList("tier_list"), plugin.getLogger());
        boards.clear();
    }

    // -------------------------------------------------------------------------
    // Reading
    // -------------------------------------------------------------------------

    /** From the worst to the best. */
    public List<Tier> tiers() {
        return tiers;
    }

    public Tier find(String id) {
        int index = indexOf(id);
        return index < 0 ? null : tiers.get(index);
    }

    private int indexOf(String id) {
        for (int i = 0; i < tiers.size(); i++) {
            if (tiers.get(i).id().equalsIgnoreCase(id)) return i;
        }
        return -1;
    }

    /** -1 if the player has no tier with this kit, or one that isn't in the config anymore. */
    private int rank(UUID player, String kit) {
        HeldTier held = store.tier(player, kit);
        return held == null ? -1 : indexOf(held.tier());
    }

    /** Null if the player is untested. */
    public Tier tier(UUID player, String kit) {
        int rank = rank(player, kit);
        return rank < 0 ? null : tiers.get(rank);
    }

    /** The name of the tier with this value on a leaderboard. */
    public String nameOf(double boardValue) {
        int index = (int) boardValue - 1;
        return index < 0 || index >= tiers.size() ? "-" : tiers.get(index).name();
    }

    public Leaderboard board(String kit) {
        return boards.computeIfAbsent(kit == null ? "" : kit, k -> {
            List<HeldTier> held = kit == null ? new ArrayList<>() : new ArrayList<>(store.tiers(kit));
            held.removeIf(tier -> indexOf(tier.tier()) < 0);
            held.sort(Comparator.<HeldTier>comparingInt(tier -> -indexOf(tier.tier())).thenComparingLong(HeldTier::given));
            List<Leaderboard.Place> places = new ArrayList<>();
            for (HeldTier tier : held) {
                places.add(new Leaderboard.Place(places.size() + 1, tier.player(), store.name(tier.player()),
                        indexOf(tier.tier()) + 1));
            }
            return new Leaderboard(new Leaderboard.Key(StatType.TIER, kit, StatsPeriod.ALL), places);
        });
    }

    // -------------------------------------------------------------------------
    // Set by admins
    // -------------------------------------------------------------------------

    public void set(Target player, String kit, Tier tier) {
        store.saveTier(new HeldTier(player.uuid(), kit, tier.id(), System.currentTimeMillis()), player.name());
        boards.clear();
    }

    public boolean clear(UUID player, String kit) {
        boards.clear();
        return store.deleteTier(player, kit);
    }

    /** The kit is null for every kit. Returns false if that changes nothing. */
    public boolean addTester(Target player, String kit) {
        return store.addTester(tester(player.uuid(), kit), player.name());
    }

    public boolean removeTester(UUID player, String kit) {
        return store.removeTester(tester(player, kit));
    }

    private static Tester tester(UUID player, String kit) {
        return new Tester(player, kit == null ? "" : kit.toLowerCase(Locale.ROOT));
    }

    // -------------------------------------------------------------------------
    // Testing
    // -------------------------------------------------------------------------

    public boolean isTester(Player player, String kit) {
        return store.isTester(player.getUniqueId(), kit);
    }

    /** The tiers this tester can give, from the worst to the best: all below their own. */
    public List<Tier> givable(UUID tester, String kit) {
        return tiers.subList(0, Math.max(0, rank(tester, kit)));
    }

    /** Tells the testers of the kit who are online. */
    public void announceWaiting(Player waiting, Kit kit) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.equals(waiting) && isTester(player, kit.getName())) {
                Messages.send(player, "tier.waiting", "player", waiting.getName(), "kit", kit.getName());
            }
        }
    }

    /** Starts the test of someone in the queue. The tester is told if that isn't possible. */
    public void start(Player tester, UUID waiting, Kit kit) {
        if (!checkAccess(tester)) return;
        String kitName = kit.getName();
        Player player = Bukkit.getPlayer(waiting);
        if (!isTester(tester, kitName)) {
            Messages.send(tester, "error.not-a-tester", "kit", kitName);
        } else if (givable(tester.getUniqueId(), kitName).isEmpty()) {
            Messages.send(tester, "error.tester-needs-tier", "kit", kitName);
        } else if (player == null || !PvpPlus.getInstance().getTierQueue().isWaitingFor(waiting, kitName)) {
            Messages.send(tester, "error.proposal-gone");
        } else if (player.equals(tester)) {
            Messages.send(tester, "error.self-target");
        } else if (rank(waiting, kitName) >= rank(tester.getUniqueId(), kitName)) {
            Messages.send(tester, "error.tier-too-high", "player", player.getName());
        } else if (fightManager.isInFight(tester)) {
            Messages.send(tester, "error.in-fight");
        } else {
            startFight(tester, player, kit);
        }
    }

    private void startFight(Player tester, Player player, Kit kit) {
        Arena arena = arenaManager.getAvailableArena().orElse(null);
        if (arena == null) {
            Messages.send(tester, "error.no-arena");
            return;
        }
        Target testerTarget = new Target(tester.getUniqueId(), tester.getName());
        Target target = new Target(player.getUniqueId(), player.getName());
        FightTeam testerTeam = new FightTeam(tester.getName(), List.of(tester.getUniqueId()));
        FightTeam playerTeam = new FightTeam(player.getName(), List.of(player.getUniqueId()));
        boolean started = fightManager.startFight(FightType.TIER_TEST, List.of(testerTeam, playerTeam), arena, kit,
                kit.getDefaultRounds(), (winner, decided) -> finish(testerTarget, target, kit.getName(),
                        playerTeam.getRoundWins(), testerTeam.getRoundWins(), decided));
        if (!started) Messages.send(tester, "error.fight-start-failed");
    }

    private void finish(Target tester, Target player, String kit, int won, int lost, boolean decided) {
        if (!decided) {
            tell(tester.uuid(), "tier.abandoned", "player", player.name(), "kit", kit);
            tell(player.uuid(), "tier.abandoned", "player", player.name(), "kit", kit);
            return;
        }
        if (PvpPlus.getInstance().getPluginConfig().getChoice(ConfigSetting.TIER_MODE).equals("auto")) {
            Tier tier = automatic(givable(tester.uuid(), kit), 100.0 * won / Math.max(1, won + lost));
            if (tier != null) {
                give(tester.uuid(), player, kit, tier);
                return;
            }
        }
        PendingTest test = new PendingTest(tester.uuid(), player.uuid(), kit, won, lost);
        store.addPending(test, player.name());
        tell(player.uuid(), "tier.undecided", "player", tester.name(), "kit", kit);
        tell(tester.uuid(), "tier.choose", "player", player.name(), "kit", kit);
        Bukkit.getScheduler().runTaskLater(PvpPlus.getInstance(), () -> {
            Player online = Bukkit.getPlayer(tester.uuid());
            if (online == null || fightManager.isInFight(online) || GuiManager.hasMenu(online)) return;
            if (pending(online).contains(test)) new TierGiveMenu(online, null, test).open();
        }, MENU_DELAY_TICKS);
    }

    /** The best tier that this percentage of rounds is enough for. Null if there is none. */
    private static Tier automatic(List<Tier> givable, double percentage) {
        Tier best = null;
        for (Tier tier : givable) {
            if (tier.auto() >= 0 && percentage >= tier.auto()) best = tier;
        }
        return best;
    }

    public List<PendingTest> pending(Player tester) {
        return store.pending(tester.getUniqueId());
    }

    /** The tier the tester chose. Null gives none. */
    public void decide(Player tester, PendingTest test, Tier tier) {
        // Their own tier may have changed since the menu was opened
        if (tier != null && !givable(tester.getUniqueId(), test.kit()).contains(tier)) {
            Messages.send(tester, "error.tester-needs-tier", "kit", test.kit());
            return;
        }
        if (!store.removePending(test)) return;
        Target player = new Target(test.player(), store.name(test.player()));
        if (tier == null) Messages.send(tester, "tier.dismissed", "player", player.name(), "kit", test.kit());
        else give(tester.getUniqueId(), player, test.kit(), tier);
    }

    private void give(UUID tester, Target player, String kit, Tier tier) {
        set(player, kit, tier);
        tell(player.uuid(), "tier.received", "kit", kit, "tier", tier.display());
        tell(tester, "tier.given", "player", player.name(), "kit", kit, "tier", tier.display());
    }

    private static void tell(UUID uuid, String path, Object... placeholders) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) Messages.send(player, path, placeholders);
    }
}
