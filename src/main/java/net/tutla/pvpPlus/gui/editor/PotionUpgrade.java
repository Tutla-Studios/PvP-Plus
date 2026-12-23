package net.tutla.pvpPlus.gui.editor;

import org.bukkit.potion.PotionType;

import java.util.Arrays;
import java.util.List;

/** Vanilla potions are normal, stronger or longer, and never both of the last two. */
enum PotionUpgrade {
    NORMAL(""), STRONG("STRONG_"), LONG("LONG_");

    private final String prefix;

    PotionUpgrade(String prefix) {
        this.prefix = prefix;
    }

    /** Every potion once, without its stronger and longer versions. */
    static List<PotionType> families() {
        return Arrays.stream(PotionType.values()).filter(type -> of(type) == NORMAL).toList();
    }

    static PotionUpgrade of(PotionType type) {
        if (type == null) return NORMAL;
        if (type.name().startsWith(STRONG.prefix)) return STRONG;
        if (type.name().startsWith(LONG.prefix)) return LONG;
        return NORMAL;
    }

    static PotionType family(PotionType type) {
        return NORMAL.apply(type);
    }

    /** This version of the potion, or null if there is none. */
    PotionType apply(PotionType type) {
        if (type == null) return null;
        String name = prefix + type.name().substring(of(type).prefix.length());
        for (PotionType each : PotionType.values()) if (each.name().equals(name)) return each;
        return null;
    }
}
