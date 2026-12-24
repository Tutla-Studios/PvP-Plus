package net.tutla.pvpPlus.rating;

import net.tutla.pvpPlus.message.Messages;

import java.util.Map;
import java.util.logging.Logger;

/** Reads values from the entries of the lists in the config. */
final class RatingConfig {
    private RatingConfig() {}

    static String text(Map<?, ?> entry, String key, String fallback) {
        Object value = entry.get(key);
        return value == null ? fallback : String.valueOf(value);
    }

    static int number(Map<?, ?> entry, String key, int fallback) {
        return entry.get(key) instanceof Number number ? number.intValue() : fallback;
    }

    static String color(Map<?, ?> entry, String list, String name, Logger logger) {
        String color = text(entry, "color", "");
        String problem = Messages.findProblem(color);
        if (problem == null) return color;
        logger.warning("The color of " + name + " in " + list + " in config.yml is invalid: " + problem);
        return "";
    }
}
