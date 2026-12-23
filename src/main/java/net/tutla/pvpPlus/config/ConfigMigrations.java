package net.tutla.pvpPlus.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.util.List;
import java.util.function.Consumer;

/**
 * Changes to config.yml that can't be worked out by comparing the old file with the new one.
 *
 * Adding or deleting a line needs nothing here: edit src/main/resources/config.yml and
 * ConfigMigrator adds or removes it on servers that already have a config.
 *
 * To rename a line without losing the admin's value, or to push a new default over it:
 *   1. bump config-version in src/main/resources/config.yml
 *   2. add a step for that version to STEPS, e.g.
 *        rename(2, "messages.error.no-arena", "messages.error.arenas-full"),
 *        resetToDefault(2, "messages.fight.kill")
 */
final class ConfigMigrations {

    /** Runs on configs older than the given version, before lines are added and removed. */
    record Step(int version, Consumer<YamlConfiguration> change) {}

    /** Applied from top to bottom, so keep versions in ascending order. */
    static final List<Step> STEPS = List.of();

    private ConfigMigrations() {}

    static Step rename(int version, String from, String to) {
        return new Step(version, config -> {
            if (!config.contains(from)) return;
            Object value = config.get(from);
            config.set(from, null);
            config.set(to, value);
        });
    }

    static Step resetToDefault(int version, String path) {
        return new Step(version, config -> config.set(path, null));
    }
}
