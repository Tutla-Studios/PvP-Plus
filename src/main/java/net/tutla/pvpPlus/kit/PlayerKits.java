package net.tutla.pvpPlus.kit;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** The kits players made themselves, in player-kits/<uuid>/<name>.kit. */
public class PlayerKits {
    private static final String EXTENSION = ".kit";
    private static final String NAME_PATTERN = "[A-Za-z0-9_-]{1,16}";

    private final File folder;
    private final KitSerializer serializer;
    private final Logger log;
    private final Map<UUID, Map<String, Kit>> kits = new HashMap<>(); // owner -> lower case name -> kit

    public enum Result { DONE, BAD_NAME, EXISTS, LIMIT, NOT_FOUND, NOT_SAVED }

    public PlayerKits(File dataFolder, KitSerializer serializer, Logger log) {
        this.folder = new File(dataFolder, "player-kits");
        this.serializer = serializer;
        this.log = log;
    }

    public static boolean isEnabled() {
        return PvpPlus.getInstance().getPluginConfig().getBoolean(ConfigSetting.CUSTOM_KITS);
    }

    /** Whether the player can open the custom kit menus now. Tells them why if not. */
    public static boolean checkAccess(Player player) {
        if (!isEnabled()) {
            Messages.send(player, "error.custom-kits-disabled");
            return false;
        }
        if (PvpPlus.getInstance().getFightManager().isInFight(player)) {
            Messages.send(player, "error.in-fight");
            return false;
        }
        return true;
    }

    /**
     * A copy of the kit to fight with, so later edits don't change it. Null, with a message to the player,
     * if the kit can't be used.
     */
    public static Kit prepare(Player player, Kit kit) {
        Kit copy = kit.copy();
        if (!kit.isPlayerMade()) return copy;
        if (!isEnabled()) {
            Messages.send(player, "error.custom-kits-disabled");
            return null;
        }
        KitRules.clean(copy);
        if (!copy.hasItems()) {
            Messages.send(player, "error.kit-empty", "kit", kit.getName());
            return null;
        }
        return copy;
    }

    // -------------------------------------------------------------------------
    // Access
    // -------------------------------------------------------------------------

    public Collection<Kit> list(Player player) {
        return List.copyOf(kitsOf(player.getUniqueId()).values());
    }

    public Kit get(Player player, String name) {
        return kitsOf(player.getUniqueId()).get(key(name));
    }

    /** False once the kit was deleted. */
    public boolean exists(Player player, Kit kit) {
        return get(player, kit.getName()) == kit;
    }

    public void unload(Player player) {
        kits.remove(player.getUniqueId());
    }

    // -------------------------------------------------------------------------
    // Changes
    // -------------------------------------------------------------------------

    /** Makes an empty kit, or a copy of another one without the items players can't have. */
    public Result create(Player player, String name, Kit source) {
        Result problem = checkNew(player, name);
        if (problem != Result.DONE) return problem;

        Kit kit = source == null ? new Kit(name, true) : source.copy(name, true);
        kit.setOwner(player.getUniqueId());
        if (source != null) KitRules.clean(kit);
        if (kit.hasIcon() && !KitRules.isAllowed(kit.getIcon().getType())) kit.setIcon(new ItemStack(Material.IRON_SWORD));
        if (!save(kit)) return Result.NOT_SAVED;
        kitsOf(player.getUniqueId()).put(key(name), kit);
        return Result.DONE;
    }

    public Result rename(Player player, String from, String to) {
        Kit kit = get(player, from);
        if (kit == null) return Result.NOT_FOUND;
        if (!to.matches(NAME_PATTERN)) return Result.BAD_NAME;
        boolean onlyCase = from.equalsIgnoreCase(to);
        if (!onlyCase && isTaken(player, to)) return Result.EXISTS;
        try {
            Files.move(file(kit.getOwner(), kit.getName()).toPath(), file(kit.getOwner(), to).toPath());
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not rename kit " + from + " of " + player.getName(), e);
            return Result.NOT_SAVED;
        }
        Map<String, Kit> own = kitsOf(player.getUniqueId());
        own.remove(key(from));
        kit.setName(to);
        own.put(key(to), kit);
        return Result.DONE;
    }

    public boolean delete(Player player, Kit kit) {
        if (!exists(player, kit)) return false;
        try {
            Files.deleteIfExists(file(kit.getOwner(), kit.getName()).toPath());
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not delete kit " + kit.getName() + " of " + player.getName(), e);
            return false;
        }
        kitsOf(player.getUniqueId()).remove(key(kit.getName()));
        return true;
    }

    public boolean save(Kit kit) {
        return serializer.write(kit, file(kit.getOwner(), kit.getName()));
    }

    /** The first unused name out of kit1, kit2 and so on, or based on another kit's name. */
    public String freeName(Player player, String base) {
        String start = base.replaceAll("[^A-Za-z0-9_-]", "");
        if (start.isEmpty()) start = "kit";
        start = start.substring(0, Math.min(start.length(), 13));
        for (int i = 1; ; i++) {
            if (!isTaken(player, start + i)) return start + i;
        }
    }

    private Result checkNew(Player player, String name) {
        if (!name.matches(NAME_PATTERN)) return Result.BAD_NAME;
        if (isTaken(player, name)) return Result.EXISTS;
        int max = PvpPlus.getInstance().getPluginConfig().getInt(ConfigSetting.CUSTOM_KITS_MAX);
        return kitsOf(player.getUniqueId()).size() >= max ? Result.LIMIT : Result.DONE;
    }

    /** Also true for a file that couldn't be read, so it is never overwritten. */
    private boolean isTaken(Player player, String name) {
        return get(player, name) != null || file(player.getUniqueId(), name).exists();
    }

    // -------------------------------------------------------------------------
    // Files
    // -------------------------------------------------------------------------

    private Map<String, Kit> kitsOf(UUID owner) {
        Map<String, Kit> own = kits.get(owner);
        if (own == null) {
            own = load(owner);
            kits.put(owner, own);
        }
        return own;
    }

    private Map<String, Kit> load(UUID owner) {
        Map<String, Kit> own = new TreeMap<>();
        File[] files = new File(folder, owner.toString()).listFiles((dir, name) -> name.endsWith(EXTENSION));
        if (files == null) return own;
        List<File> failed = new ArrayList<>();
        for (File file : files) {
            String name = file.getName().substring(0, file.getName().length() - EXTENSION.length());
            try {
                Kit saved = serializer.loadFrom(file);
                if (saved == null) continue;
                Kit kit = saved.copy(name, true);
                kit.setOwner(owner);
                own.put(key(name), kit);
            } catch (Exception e) {
                failed.add(file);
            }
        }
        if (!failed.isEmpty()) log.severe("Could not read these player kits: " + failed);
        return own;
    }

    private File file(UUID owner, String name) {
        return new File(new File(folder, owner.toString()), name + EXTENSION);
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
