package net.tutla.pvpPlus.hologram;

import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlHolograms;
import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsPeriod;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;

/** Remembers which holograms were placed and where, since CraftyTML doesn't keep them across restarts. */
public class HologramManager implements Listener {

    /** Holds the world's name, so a hologram isn't lost while its world is unloaded. */
    public record Placement(String world, double x, double y, double z, float yaw) {
        static Placement of(Location at) {
            return new Placement(at.getWorld().getName(), at.getX(), at.getY(), at.getZ(), at.getYaw());
        }

        public Location toLocation() {
            World loaded = Bukkit.getWorld(world);
            return loaded == null ? null : new Location(loaded, x, y, z, yaw, 0);
        }
    }

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, Hologram> holograms = new TreeMap<>();
    private boolean readable = true;
    private List<String> shownKits = List.of();

    public HologramManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "holograms.yml");
    }

    public void enable() {
        load();
        if (!CtmlFiles.isInstalled()) return;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        respawnAll();
        Bukkit.getScheduler().runTaskTimer(plugin, this::update, 20L, 20L);
    }

    public void disable() {
        if (CtmlFiles.isInstalled()) holograms.keySet().forEach(CtmlHolograms::remove);
    }

    // -------------------------------------------------------------------------
    // Changes. These return false if the file could not be saved.
    // -------------------------------------------------------------------------

    public boolean put(String id, Hologram hologram) {
        Hologram before = holograms.put(id, hologram);
        if (!save()) {
            if (before == null) holograms.remove(id);
            else holograms.put(id, before);
            return false;
        }
        spawn(id);
        return true;
    }

    public boolean remove(String id) {
        Hologram before = holograms.remove(id);
        if (!save()) {
            if (before != null) holograms.put(id, before);
            return false;
        }
        CtmlHolograms.remove(id);
        return true;
    }

    public boolean exists(String id) {
        return holograms.containsKey(id);
    }

    public Hologram get(String id) {
        return holograms.get(id);
    }

    public Map<String, Hologram> getAll() {
        return Collections.unmodifiableMap(holograms);
    }

    /** The first unused name of the form leaderboard-1. */
    public String freeId(HologramTemplate template) {
        int number = 1;
        while (exists(template.key + "-" + number)) number++;
        return template.key + "-" + number;
    }

    // -------------------------------------------------------------------------
    // Showing
    // -------------------------------------------------------------------------

    public void respawnAll() {
        if (!CtmlFiles.isInstalled()) return;
        shownKits = CtmlHolograms.describeKits();
        holograms.keySet().forEach(this::spawn);
    }

    private void spawn(String id) {
        Hologram hologram = holograms.get(id);
        if (!hologram.isAvailable()) {
            CtmlHolograms.remove(id); // shown again when its feature is turned on
            return;
        }
        Location at = hologram.at().toLocation();
        if (at != null) CtmlHolograms.spawn(id, hologram, at);
    }

    private void update() {
        if (holograms.isEmpty() || !CtmlFiles.isInstalled()) return;
        if (!CtmlHolograms.describeKits().equals(shownKits)) respawnAll();
        else holograms.forEach(CtmlHolograms::update);
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        if (!CtmlFiles.isInstalled()) return;
        holograms.forEach((id, hologram) -> {
            if (hologram.at().world().equals(event.getWorld().getName())) spawn(id);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        CtmlHolograms.forget(event.getPlayer());
    }

    // -------------------------------------------------------------------------
    // File
    // -------------------------------------------------------------------------

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            readable = false; // never save over a file that could still be repaired
            plugin.getLogger().log(Level.SEVERE, "Could not read holograms.yml, so no holograms are shown", e);
            return;
        }
        for (String id : yaml.getKeys(false)) {
            ConfigurationSection section = yaml.getConfigurationSection(id);
            if (section == null) continue;
            Placement at = new Placement(section.getString("world", "world"),
                    section.getDouble("x"), section.getDouble("y"), section.getDouble("z"),
                    (float) section.getDouble("yaw"));
            // Holograms from before there were templates are all queues
            HologramTemplate template = HologramTemplate.fromKey(section.getString("template", "queue"));
            if (template == null) {
                plugin.getLogger().warning("The hologram " + id + " has an unknown template, so it is shown as a queue");
                template = HologramTemplate.QUEUE;
            }
            StatType stat = StatType.fromKey(section.getString("stat", ""));
            StatsPeriod period = StatsPeriod.fromKey(section.getString("period", ""));
            holograms.put(id, new Hologram(template, at, stat != null ? stat : StatType.WINS, section.getString("kit"),
                    period != null ? period : StatsPeriod.ALL, Math.clamp(section.getInt("places"), 0, ConfigSetting.LEADERBOARD_PLACES.max)));
        }
    }

    private boolean save() {
        if (!readable) return false;
        YamlConfiguration yaml = new YamlConfiguration();
        holograms.forEach((id, hologram) -> {
            Placement placement = hologram.at();
            yaml.set(id + ".template", hologram.template().key);
            if (hologram.template() == HologramTemplate.LEADERBOARD) {
                yaml.set(id + ".stat", hologram.stat().key);
                yaml.set(id + ".kit", hologram.kit()); // left out for all kits
                yaml.set(id + ".period", hologram.period().key);
                if (hologram.places() > 0) yaml.set(id + ".places", hologram.places());
            }
            yaml.set(id + ".world", placement.world());
            yaml.set(id + ".x", placement.x());
            yaml.set(id + ".y", placement.y());
            yaml.set(id + ".z", placement.z());
            yaml.set(id + ".yaw", (double) placement.yaw());
        });
        try {
            yaml.save(file);
            return true;
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save holograms.yml", e);
            return false;
        }
    }
}
