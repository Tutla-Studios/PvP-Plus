package net.tutla.pvpPlus.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

/** Brings a server's config.yml in line with the one bundled in the jar, keeping the admin's values. */
final class ConfigMigrator {

    static final String VERSION_KEY = "config-version";

    record Result(YamlConfiguration config, int fromVersion, int toVersion,
                  List<String> added, List<String> removed) {
        boolean changed() {
            return fromVersion != toVersion || !added.isEmpty() || !removed.isEmpty();
        }
    }

    private ConfigMigrator() {}

    /**
     * Fills the bundled config with the user's values. Starting from the bundled file means
     * new lines, line order and comments always match the current version.
     * Both arguments are modified.
     */
    static Result migrate(YamlConfiguration user, YamlConfiguration bundled) {
        int from = user.getInt(VERSION_KEY, 0); // configs from before versioning have no version
        int to = bundled.getInt(VERSION_KEY);

        for (ConfigMigrations.Step step : ConfigMigrations.STEPS) {
            if (step.version() > from && step.version() <= to) step.change().accept(user);
        }

        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();

        for (String path : List.copyOf(bundled.getKeys(true))) {
            if (path.equals(VERSION_KEY) || bundled.isConfigurationSection(path)) continue;
            if (isValue(user, path)) bundled.set(path, user.get(path));
            else added.add(path);
        }

        for (String path : user.getKeys(true)) {
            if (path.equals(VERSION_KEY) || !isValue(user, path) || isValue(bundled, path)) continue;
            // Settings that are unset by default aren't in the bundled file, but are still in use
            if (isSetting(path)) bundled.set(path, user.get(path));
            else removed.add(path);
        }

        return new Result(bundled, from, to, added, removed);
    }

    private static boolean isValue(YamlConfiguration config, String path) {
        return config.contains(path) && !config.isConfigurationSection(path);
    }

    private static boolean isSetting(String path) {
        for (ConfigSetting setting : ConfigSetting.values()) {
            if (path.equals(setting.key) || path.startsWith(setting.key + ".")) return true;
        }
        return false;
    }
}
