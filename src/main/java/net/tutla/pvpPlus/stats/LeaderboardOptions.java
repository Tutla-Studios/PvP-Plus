package net.tutla.pvpPlus.stats;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.config.PluginConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** What the config lets players choose on leaderboards. Holograms and placeholders can show anything. */
public final class LeaderboardOptions {
    /** What stands for all kits together in commands and the config. */
    public static final String ALL_KITS = "all";

    private LeaderboardOptions() {}

    private static PluginConfig config() {
        return PvpPlus.getInstance().getPluginConfig();
    }

    /** How many places are shown, unless a hologram has its own number. */
    public static int places() {
        return config().getInt(ConfigSetting.LEADERBOARD_PLACES);
    }

    /** Empty if every stat on offer belongs to a feature that is turned off. */
    public static List<StatType> stats() {
        return config().getLeaderboardOption("stats").stream()
                .map(StatType::fromKey)
                .filter(stat -> stat != null && stat.isAvailable())
                .distinct()
                .toList();
    }

    /** Null stands for all kits together. Never empty. */
    public static List<String> kits(StatType stat) {
        List<String> offered = config().getLeaderboardOption("kits");
        List<String> kits = new ArrayList<>();
        for (String kit : StatsManager.kitChoices()) {
            if (kit == null && stat == StatType.TIER) continue;
            if (StatsManager.CUSTOM_KIT.equals(kit) && !stat.isCounted()) continue;
            if (offered.contains("*") || offered.stream().anyMatch(name -> name.equalsIgnoreCase(keyOf(kit)))) kits.add(kit);
        }
        if (kits.isEmpty()) kits.add(stat == StatType.TIER ? firstKit() : null);
        return kits;
    }

    /** Never empty. */
    public static List<StatsPeriod> periods(StatType stat) {
        if (!stat.isCounted()) return List.of(StatsPeriod.ALL);
        List<StatsPeriod> periods = config().getLeaderboardOption("periods").stream()
                .map(StatsPeriod::fromKey)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return periods.isEmpty() ? Arrays.asList(StatsPeriod.values()) : periods;
    }

    /** The board that opens first. Null if there is nothing to show. */
    public static Leaderboard.Key defaultKey() {
        List<StatType> stats = stats();
        if (stats.isEmpty()) return null;
        StatType stat = StatType.fromKey(config().getChoice(ConfigSetting.LEADERBOARD_DEFAULT_STAT));
        return defaultKey(stats.contains(stat) ? stat : stats.getFirst());
    }

    /** The board of this stat that opens first. */
    public static Leaderboard.Key defaultKey(StatType stat) {
        List<String> kits = kits(stat);
        String kit = StatsManager.parseKit(config().getLeaderboardOption("default_kit").getFirst());
        List<StatsPeriod> periods = periods(stat);
        StatsPeriod period = StatsPeriod.fromKey(config().getChoice(ConfigSetting.LEADERBOARD_DEFAULT_PERIOD));
        return new Leaderboard.Key(stat, kits.contains(kit) ? kit : kits.getFirst(),
                periods.contains(period) ? period : periods.getFirst());
    }

    /** The first server kit, or null if there are none. */
    static String firstKit() {
        return StatsManager.kitChoices().stream()
                .filter(kit -> kit != null && !kit.equals(StatsManager.CUSTOM_KIT))
                .findFirst().orElse(null);
    }

    /** How one of the kit choices is written in commands and the config. */
    public static String keyOf(String kit) {
        if (kit == null) return ALL_KITS;
        return kit.equals(StatsManager.CUSTOM_KIT) ? "custom" : kit;
    }
}
