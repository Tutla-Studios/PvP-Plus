package net.tutla.pvpPlus.kit;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * How players arranged the server's kits, in kit-layouts/<uuid>.yml. Only the order of the slots is
 * saved, never items, so a layout can't change what is in a kit.
 */
public class KitLayouts {
    private final File folder;
    private final Logger log;
    private final Map<UUID, YamlConfiguration> files = new HashMap<>();

    public KitLayouts(File dataFolder, Logger log) {
        this.folder = new File(dataFolder, "kit-layouts");
        this.log = log;
    }

    /** Armor stays where it is worn. */
    public static boolean canMove(int index) {
        return index < KitLayout.STORAGE || index == KitLayout.OFFHAND;
    }

    public static int[] defaultOrder() {
        int[] order = new int[KitLayout.SIZE];
        Arrays.setAll(order, i -> i);
        return order;
    }

    /** For each slot, the slot of the kit its item comes from. */
    public int[] getOrder(Player player, Kit kit) {
        YamlConfiguration file = file(player);
        String key = key(kit);
        // An admin changed the kit since, so the old order would only scatter its items
        if (!items(kit).equals(file.getString(key + "/items"))) return defaultOrder();
        List<Integer> saved = file.getIntegerList(key + "/order");
        int[] order = saved.stream().mapToInt(Integer::intValue).toArray();
        return isValid(order) ? order : defaultOrder();
    }

    public boolean setOrder(Player player, Kit kit, int[] order) {
        if (!isValid(order)) return false;
        YamlConfiguration file = file(player);
        String key = key(kit);
        file.set(key, null);
        if (!Arrays.equals(order, defaultOrder())) {
            file.set(key + "/items", items(kit));
            file.set(key + "/order", Arrays.stream(order).boxed().toList());
        }
        try {
            file.save(path(player));
            return true;
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not save the kit layouts of " + player.getName(), e);
            return false;
        }
    }

    /** The kit the way this player arranged it. Kits made by players are used as they are. */
    public Kit arrange(Player player, Kit kit) {
        if (kit.isPlayerMade() || !PlayerKits.isEnabled()) return kit;
        int[] order = getOrder(player, kit);
        ItemStack[] items = KitLayout.read(kit);
        ItemStack[] arranged = new ItemStack[KitLayout.SIZE];
        for (int i = 0; i < arranged.length; i++) arranged[i] = items[order[i]];
        Kit copy = kit.copy();
        KitLayout.write(copy, arranged);
        return copy;
    }

    public void unload(Player player) {
        files.remove(player.getUniqueId());
    }

    /** Every slot is used exactly once, so no item is lost or doubled. */
    private static boolean isValid(int[] order) {
        if (order.length != KitLayout.SIZE) return false;
        boolean[] used = new boolean[KitLayout.SIZE];
        for (int i = 0; i < order.length; i++) {
            int from = order[i];
            if (from < 0 || from >= used.length || used[from]) return false;
            if (!canMove(i) && from != i) return false;
            used[from] = true;
        }
        return true;
    }

    /** Changes when the kit gets other items or they are moved, but not for a new enchantment. */
    private static String items(Kit kit) {
        StringBuilder items = new StringBuilder();
        for (ItemStack item : KitLayout.read(kit)) items.append(item == null ? "-" : item.getType().name()).append(',');
        return Integer.toHexString(items.toString().hashCode());
    }

    private YamlConfiguration file(Player player) {
        return files.computeIfAbsent(player.getUniqueId(), uuid -> {
            YamlConfiguration file = new YamlConfiguration();
            file.options().pathSeparator('/'); // kit names may contain dots
            if (path(player).exists()) {
                try {
                    file.load(path(player));
                } catch (Exception e) {
                    log.log(Level.WARNING, "Could not read the kit layouts of " + player.getName(), e);
                }
            }
            return file;
        });
    }

    private File path(Player player) {
        return new File(folder, player.getUniqueId() + ".yml");
    }

    private static String key(Kit kit) {
        return kit.getName().toLowerCase(Locale.ROOT);
    }
}
