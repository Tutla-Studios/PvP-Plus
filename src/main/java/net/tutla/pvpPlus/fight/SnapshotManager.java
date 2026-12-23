package net.tutla.pvpPlus.fight;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Keeps each player's pre-fight state (see {@link PlayerSnapshot}) in memory and on disk under
 * plugins/pvp-plus/snapshots/, so items come back after a fight, a forfeit, a disconnect, or a
 * server stop or crash in the middle of a fight.
 */
public class SnapshotManager {

    private final File folder;
    private final Logger log;
    private final Map<UUID, PlayerSnapshot> snapshots = new HashMap<>();

    public SnapshotManager(File pluginDataFolder, Logger log) {
        this.folder = new File(pluginDataFolder, "snapshots");
        this.log = log;
    }

    /** True if this player has a saved state waiting to be given back (in memory or on disk). */
    public boolean has(UUID uuid) {
        return snapshots.containsKey(uuid) || fileFor(uuid).exists();
    }

    /**
     * Saves the player's current state, unless one is already saved. A saved state is only ever
     * replaced by giving it back first, so later rounds can't overwrite it with kit items.
     */
    public void save(Player player) {
        UUID uuid = player.getUniqueId();
        if (has(uuid)) return;

        PlayerSnapshot snapshot = PlayerSnapshot.capture(player);
        snapshots.put(uuid, snapshot);

        folder.mkdirs();
        try {
            snapshot.toYaml().save(fileFor(uuid));
        } catch (IOException e) {
            log.severe("Could not write the inventory backup for " + player.getName()
                    + " (it is still kept in memory): " + e.getMessage());
        }
    }

    /**
     * Gives the player back their saved state and forgets it. Returns the snapshot that was applied
     * (so the caller can use its location), or null if nothing was saved.
     */
    public PlayerSnapshot restore(Player player) {
        UUID uuid = player.getUniqueId();
        PlayerSnapshot snapshot = snapshots.remove(uuid);
        File file = fileFor(uuid);

        if (snapshot == null && file.exists()) {
            try {
                YamlConfiguration yaml = new YamlConfiguration();
                yaml.load(file); // throws on a broken file, unlike loadConfiguration
                if (!yaml.contains("format") || !yaml.contains("inventory")) {
                    throw new IllegalStateException("missing inventory data");
                }
                snapshot = PlayerSnapshot.fromYaml(yaml);
            } catch (Exception e) {
                // Move it aside so it doesn't block future backups, and keep it for a manual restore.
                File broken = new File(folder, file.getName() + ".broken");
                boolean moved = file.renameTo(broken);
                log.severe("Could not read the inventory backup for " + player.getName()
                        + ": " + e.getMessage() + ". The file was kept at "
                        + (moved ? broken.getPath() : file.getPath())
                        + " so the items can be given back by hand.");
                return null;
            }
        }
        if (snapshot == null) return null;

        snapshot.apply(player);
        if (file.exists() && !file.delete()
                && !file.renameTo(new File(folder, file.getName() + ".restored"))) {
            log.warning("Could not remove the used inventory backup " + file.getPath()
                    + "; delete it by hand so it isn't given back twice.");
        }
        return snapshot;
    }

    private File fileFor(UUID uuid) {
        return new File(folder, uuid + ".yml");
    }
}
