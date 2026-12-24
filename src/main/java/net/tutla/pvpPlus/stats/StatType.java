package net.tutla.pvpPlus.stats;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.RankedManager;
import net.tutla.pvpPlus.rating.TierManager;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** What a leaderboard can be sorted by. */
public enum StatType {
    WINS("wins", true),
    WINRATE("winrate", true),
    STREAK("streak", true),
    BEST_STREAK("best-streak", true),
    KILLS("kills", false),
    KDR("kdr", false),
    DAMAGE("damage", false),
    PLAYTIME("playtime", false),
    LOSSES("losses", true),
    FIGHTS("fights", false),
    ROUNDS_WON("rounds-won", false),
    DEATHS("deaths", false),
    HITS("hits", false),
    COMBO("combo", false),
    TOTEMS("totems", false),
    /** Not counted from fights, but kept by RankedManager. */
    ELO("elo", false),
    /** Not counted from fights, but kept by TierManager. Only exists for single kits. */
    TIER("tier", false);

    public final String key;
    /** Only counts 1v1 duels, queue fights and ranked queue fights. */
    final boolean rankedOnly;

    StatType(String key, boolean rankedOnly) {
        this.key = key;
        this.rankedOnly = rankedOnly;
    }

    public static StatType fromKey(String key) {
        for (StatType type : values()) {
            if (type.key.equalsIgnoreCase(key)) return type;
        }
        return null;
    }

    public static List<String> keys() {
        return Arrays.stream(values()).map(type -> type.key).toList();
    }

    /** Whether this comes from recorded fights, so it can be limited to a period and to custom kits. */
    public boolean isCounted() {
        return this != ELO && this != TIER;
    }

    /** Whether the feature this belongs to is turned on. */
    public boolean isAvailable() {
        return switch (this) {
            case ELO -> RankedManager.isEnabled();
            case TIER -> TierManager.isEnabled();
            default -> StatsManager.isEnabled();
        };
    }

    /** Tells the player if this isn't available. */
    public boolean checkAccess(Player player) {
        return switch (this) {
            case ELO -> RankedManager.checkAccess(player);
            case TIER -> TierManager.checkAccess(player);
            default -> StatsManager.checkAccess(player);
        };
    }

    public String displayName() {
        return Messages.getPlain("stats.names." + key);
    }

    public String format(double value) {
        return switch (this) {
            case WINRATE -> percent(value);
            case KDR -> ratio(value);
            case DAMAGE -> hearts(value);
            case PLAYTIME -> duration((long) value);
            case TIER -> PvpPlus.getInstance().getTierManager().nameOf(value);
            default -> String.valueOf((long) value);
        };
    }

    static String percent(double value) {
        return String.format(Locale.ROOT, "%.1f%%", value);
    }

    static String ratio(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    /** Damage is stored in half hearts. */
    static String hearts(double damage) {
        return String.format(Locale.ROOT, "%.0f", damage / 2);
    }

    static String duration(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        if (hours >= 24) return hours / 24 + "d " + hours % 24 + "h";
        if (hours > 0) return hours + "h " + minutes % 60 + "m";
        if (minutes > 0) return minutes + "m " + seconds % 60 + "s";
        return seconds + "s";
    }
}
