package net.tutla.pvpPlus.config;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class PluginConfig {
    private static final String FILE_NAME = "config.yml";
    private static final String MESSAGES = "messages";

    private final JavaPlugin plugin;
    private final File file;

    private YamlConfiguration config;
    // Read from the async chat thread, so it is replaced as a whole and never modified
    private volatile Map<String, String> messages = Map.of();

    public PluginConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), FILE_NAME);
        load();
    }

    // -------------------------------------------------------------------------
    // Load / save
    // -------------------------------------------------------------------------

    /**
     * Reads config.yml and migrates it to this version of the plugin if needed.
     * Returns false if the file could not be read or updated. It is left untouched in that case.
     */
    public boolean load() {
        if (!file.exists()) plugin.saveResource(FILE_NAME, false);

        YamlConfiguration user = new YamlConfiguration();
        try {
            user.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not read config.yml, so "
                    + (config == null ? "defaults are" : "the previous config is")
                    + " used until it is fixed", e);
            if (config == null) apply(readBundled());
            return false;
        }

        YamlConfiguration bundled = readBundled();
        int userVersion = user.getInt(ConfigMigrator.VERSION_KEY, 0);
        int bundledVersion = bundled.getInt(ConfigMigrator.VERSION_KEY);
        if (userVersion > bundledVersion) {
            // Plugin was downgraded: don't delete lines that only the newer version knows
            plugin.getLogger().warning("config.yml is from a newer plugin version (config-version "
                    + userVersion + ", this version uses " + bundledVersion + "), so it was not migrated.");
            apply(user);
            return true;
        }

        ConfigMigrator.Result result = ConfigMigrator.migrate(user, bundled);
        apply(result.config());
        if (!result.changed()) return true;

        try {
            Path backup = backup(result.fromVersion());
            result.config().save(file);
            plugin.getLogger().info("Updated config.yml from version " + result.fromVersion()
                    + " to " + result.toVersion() + ": " + result.added().size() + " lines added, "
                    + result.removed().size() + " removed. Old file saved as " + backup);
            if (!result.removed().isEmpty()) {
                plugin.getLogger().info("Removed config lines: " + String.join(", ", result.removed()));
            }
            return true;
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not update config.yml", e);
            return false;
        }
    }

    private Path backup(int version) throws IOException {
        Path dir = plugin.getDataFolder().toPath().resolve("config-backups");
        Files.createDirectories(dir);
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
        return Files.copy(file.toPath(), dir.resolve("config-v" + version + "-" + time + ".yml"));
    }

    private void apply(YamlConfiguration newConfig) {
        newConfig.options().width(1000); // don't wrap long messages when saving
        config = newConfig;
        messages = readMessages(newConfig);
    }

    private YamlConfiguration readBundled() {
        try (Reader reader = new InputStreamReader(
                Objects.requireNonNull(plugin.getResource(FILE_NAME)), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the bundled config.yml", e);
        }
    }

    // -------------------------------------------------------------------------
    // Messages
    // -------------------------------------------------------------------------

    private Map<String, String> readMessages(YamlConfiguration source) {
        Map<String, String> result = new HashMap<>();
        ConfigurationSection defaults = readBundled().getConfigurationSection(MESSAGES);
        for (String path : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(path)) continue;
            String fallback = toText(defaults.get(path));
            String text = toText(source.get(MESSAGES + "." + path, fallback));
            String problem = Messages.findProblem(text);
            if (problem != null) {
                plugin.getLogger().warning("Using the default for " + MESSAGES + "." + path
                        + " because the configured text is invalid: " + problem);
                text = fallback;
            }
            result.put(path, text);
        }
        return Map.copyOf(result);
    }

    private static String toText(Object value) {
        if (value instanceof List<?> lines) {
            return lines.stream().map(String::valueOf).collect(Collectors.joining("\n"));
        }
        return String.valueOf(value);
    }

    /** Raw MiniMessage text for a path below "messages". */
    public String getMessage(String path) {
        String text = messages.get(path);
        if (text == null) {
            plugin.getLogger().warning("Missing message in the bundled config.yml: " + path);
            return path;
        }
        return text;
    }

    /** Every message path starting with the prefix, without the prefix. */
    public List<String> getMessageKeys(String prefix) {
        return messages.keySet().stream()
                .filter(path -> path.startsWith(prefix))
                .map(path -> path.substring(prefix.length()))
                .toList();
    }

    // -------------------------------------------------------------------------
    // Settings
    // -------------------------------------------------------------------------

    public Optional<Location> getLocation(ConfigSetting setting) {
        ConfigurationSection sec = config.getConfigurationSection(setting.key);
        if (sec == null || !sec.contains("world")) return Optional.empty();
        String worldName = sec.getString("world");
        if (worldName == null) return Optional.empty();
        World world = Bukkit.getWorld(worldName);
        if (world == null) return Optional.empty();
        return Optional.of(new Location(
                world,
                sec.getDouble("x"),
                sec.getDouble("y"),
                sec.getDouble("z"),
                (float) sec.getDouble("yaw"),
                (float) sec.getDouble("pitch")
        ));
    }

    public boolean setLocation(ConfigSetting setting, Location loc) {
        String base = setting.key;
        return change(() -> {
            config.set(base + ".world", loc.getWorld().getName());
            config.set(base + ".x", loc.getX());
            config.set(base + ".y", loc.getY());
            config.set(base + ".z", loc.getZ());
            config.set(base + ".yaw", (double) loc.getYaw());
            config.set(base + ".pitch", (double) loc.getPitch());
        });
    }

    /** Reads a boolean setting, falling back to the setting's own default. */
    public boolean getBoolean(ConfigSetting setting) {
        boolean def = setting.defaultValue instanceof Boolean b && b;
        return config.getBoolean(setting.key, def);
    }

    public boolean setBoolean(ConfigSetting setting, boolean value) {
        return change(() -> config.set(setting.key, value));
    }

    /** Kept within the setting's limits, in case the file was edited by hand. */
    public int getInt(ConfigSetting setting) {
        return Math.clamp(config.getInt(setting.key, (Integer) setting.defaultValue), setting.min, setting.max);
    }

    public boolean setInt(ConfigSetting setting, int value) {
        return change(() -> config.set(setting.key, value));
    }

    /** One of the setting's choices, in lower case. */
    public String getChoice(ConfigSetting setting) {
        String value = config.getString(setting.key, "").toLowerCase(Locale.ROOT);
        return setting.choices.contains(value) ? value : (String) setting.defaultValue;
    }

    /** What leaderboards offer: a list of stats, kits or periods, or a single value. */
    public List<String> getLeaderboardOption(String name) {
        String key = "leaderboard_" + name;
        return config.isList(key) ? config.getStringList(key) : List.of(config.getString(key, ""));
    }

    /** The entries of a list like leagues, from first to last. */
    public List<Map<?, ?>> getMapList(String key) {
        return config.getMapList(key);
    }

    public List<String> getBlockedKitItems() {
        return config.getStringList("custom_kits_blocked_items");
    }

    public String getString(ConfigSetting setting) {
        return config.getString(setting.key, "");
    }

    public boolean setString(ConfigSetting setting, String value) {
        return change(() -> config.set(setting.key, value));
    }

    public boolean clearSetting(ConfigSetting setting) {
        return change(() -> config.set(setting.key, null));
    }

    /** Re-reads the file first so that edits made by hand since the last load aren't overwritten. */
    private boolean change(Runnable edit) {
        if (!load()) return false;
        edit.run();
        try {
            config.save(file);
            return true;
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save config.yml", e);
            return false;
        }
    }

    public Component describe(ConfigSetting setting) {
        return switch (setting.type) {
            case LOCATION -> getLocation(setting)
                    .map(l -> Messages.get("settings.location",
                            "location", Messages.formatLocation(l),
                            "world", l.getWorld().getName()))
                    .orElseGet(() -> Messages.get("settings.not-set"));
            case NUMBER -> Component.text(getInt(setting));
            case BOOLEAN -> Component.text(getBoolean(setting));
            case CHOICE -> Component.text(getChoice(setting));
            case CTML_FILE -> getString(setting).isBlank()
                    ? Messages.get("settings.built-in")
                    : Component.text(getString(setting));
        };
    }
}
