package net.tutla.pvpPlus.rating;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/** A league from the config, such as Iron. It has one or more levels, of which I is the best. */
public record League(String name, String color, Material icon, int levels) {
    private static final int MAX_LEVELS = 10;
    private static final String[] NUMERALS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    /** One level of a league, such as Iron II. */
    public record Step(League league, int level) {
        public String name() {
            return league.levels == 1 ? league.name : league.name + " " + NUMERALS[level - 1];
        }

        public Component display() {
            return Messages.styled(league.color, name());
        }
    }

    /** Every step from the worst to the best. Entries that can't be used are left out with a warning. */
    static List<Step> readSteps(List<Map<?, ?>> entries, Logger logger) {
        List<Step> steps = new ArrayList<>();
        for (Map<?, ?> entry : entries) {
            String name = RatingConfig.text(entry, "name", "");
            if (name.isBlank()) {
                logger.warning("Ignoring an entry of leagues in config.yml because it has no name");
                continue;
            }
            Material icon = Material.matchMaterial(RatingConfig.text(entry, "icon", "paper"));
            if (icon == null || !icon.isItem() || icon.isAir()) {
                logger.warning("The icon of the league " + name + " in config.yml is not an item");
                icon = Material.PAPER;
            }
            int levels = Math.clamp(RatingConfig.number(entry, "levels", 1), 1, MAX_LEVELS);
            League league = new League(name, RatingConfig.color(entry, "leagues", name, logger), icon, levels);
            for (int level = levels; level >= 1; level--) steps.add(new Step(league, level));
        }
        return List.copyOf(steps);
    }
}
