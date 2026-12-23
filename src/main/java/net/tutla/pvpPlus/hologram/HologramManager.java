package net.tutla.pvpPlus.hologram;

import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlHolograms;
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

/** Remembers where the queue holograms stand, since CraftyTML doesn't keep them across restarts. */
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
    private final Map<String, Placement> placements = new TreeMap<>();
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
        if (CtmlFiles.isInstalled()) placements.keySet().forEach(CtmlHolograms::remove);
    }

    // -------------------------------------------------------------------------
    // Changes. These return false if the file could not be saved.
    // -------------------------------------------------------------------------

    public boolean put(String id, Location at) {
        Placement before = placements.put(id, Placement.of(at));
        if (!save()) {
            if (before == null) placements.remove(id);
            else placements.put(id, before);
            return false;
        }
        spawn(id);
        return true;
    }

    public boolean remove(String id) {
        Placement before = placements.remove(id);
        if (!save()) {
            if (before != null) placements.put(id, before);
            return false;
        }
        CtmlHolograms.remove(id);
        return true;
    }

    public boolean exists(String id) {
        return placements.containsKey(id);
    }

    public Map<String, Placement> getAll() {
        return Collections.unmodifiableMap(placements);
    }

    // -------------------------------------------------------------------------
    // Showing
    // -------------------------------------------------------------------------

    public void respawnAll() {
        if (!CtmlFiles.isInstalled()) return;
        shownKits = CtmlHolograms.describeKits();
        placements.keySet().forEach(this::spawn);
    }

    private void spawn(String id) {
        Location at = placements.get(id).toLocation();
        if (at != null) CtmlHolograms.spawn(id, at);
    }

    private void update() {
        if (placements.isEmpty() || !CtmlFiles.isInstalled()) return;
        if (!CtmlHolograms.describeKits().equals(shownKits)) respawnAll();
        else placements.keySet().forEach(CtmlHolograms::update);
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        if (!CtmlFiles.isInstalled()) return;
        placements.forEach((id, placement) -> {
            if (placement.world().equals(event.getWorld().getName())) spawn(id);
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
            placements.put(id, new Placement(section.getString("world", "world"),
                    section.getDouble("x"), section.getDouble("y"), section.getDouble("z"),
                    (float) section.getDouble("yaw")));
        }
    }

    private boolean save() {
        if (!readable) return false;
        YamlConfiguration yaml = new YamlConfiguration();
        placements.forEach((id, placement) -> {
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
