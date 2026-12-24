package net.tutla.pvpPlus.rating;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.message.Messages;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * A tier from the config. The id is what gets saved, so the name can be changed.
 * Auto is the percentage of rounds a player has to win for it, or -1 if it is never given automatically.
 */
public record Tier(String id, String name, String color, int auto) {

    public Component display() {
        return Messages.styled(color, name);
    }

    /** Every tier from the worst to the best. Entries that can't be used are left out with a warning. */
    static List<Tier> readAll(List<Map<?, ?>> entries, Logger logger) {
        List<Tier> tiers = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (Map<?, ?> entry : entries) {
            String id = RatingConfig.text(entry, "id", "").toLowerCase(Locale.ROOT);
            if (!id.matches("[a-z0-9_-]+") || !ids.add(id)) {
                logger.warning("Ignoring the tier \"" + id + "\" in config.yml. Every tier needs its own id of a-z 0-9 _ -");
                continue;
            }
            String name = RatingConfig.text(entry, "name", id);
            tiers.add(new Tier(id, name, RatingConfig.color(entry, "tier_list", name, logger),
                    Math.clamp(RatingConfig.number(entry, "auto", -1), -1, 100)));
        }
        return List.copyOf(tiers);
    }
}
