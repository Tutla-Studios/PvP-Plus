package net.tutla.pvpPlus.kit;

import org.bukkit.inventory.ItemStack;

/** A kit as one list of 41 items: 0-35 inventory (0-8 is the hotbar), 36-39 boots to helmet, 40 offhand. */
public final class KitLayout {
    public static final int STORAGE = 36;
    public static final int OFFHAND = 40;
    public static final int SIZE = 41;

    private KitLayout() {}

    public static ItemStack[] read(Kit kit) {
        ItemStack[] items = new ItemStack[SIZE];
        copy(kit.getContents(), items, 0, STORAGE);
        copy(kit.getArmor(), items, STORAGE, 4);
        items[OFFHAND] = clean(kit.getOffhand());
        return items;
    }

    public static void write(Kit kit, ItemStack[] items) {
        ItemStack[] contents = new ItemStack[STORAGE];
        ItemStack[] armor = new ItemStack[4];
        System.arraycopy(items, 0, contents, 0, STORAGE);
        System.arraycopy(items, STORAGE, armor, 0, 4);
        kit.setContents(contents);
        kit.setArmor(armor);
        kit.setOffhand(items[OFFHAND]);
    }

    /** The slot of a 6-row menu that shows this item: inventory, hotbar, then armor and offhand. */
    public static int menuSlot(int index) {
        if (index < 9) return 27 + index;
        if (index < STORAGE) return index - 9;
        if (index < OFFHAND) return 36 + (39 - index);
        return 41;
    }

    private static void copy(ItemStack[] from, ItemStack[] to, int start, int max) {
        if (from == null) return;
        for (int i = 0; i < Math.min(from.length, max); i++) to[start + i] = clean(from[i]);
    }

    private static ItemStack clean(ItemStack item) {
        return item == null || item.getType().isAir() ? null : item.clone();
    }
}
