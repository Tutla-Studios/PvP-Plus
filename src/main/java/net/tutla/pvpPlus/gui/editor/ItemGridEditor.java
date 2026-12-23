package net.tutla.pvpPlus.gui.editor;

import net.tutla.pvpPlus.gui.menu.Menu;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/**
 * Edits a set of item slots, such as a kit or a shulker box. It works on a copy that is only written
 * back by save(), and never touches the player's own items.
 */
public abstract class ItemGridEditor extends Menu {
    private static final int NOTHING = -1;

    private final ItemStack[] items;
    private int selected = NOTHING;

    protected ItemGridEditor(Player player, Menu parent, ItemStack[] items) {
        super(player, parent);
        this.items = items.clone();
    }

    /** The menu slot that shows this item. Must be above the bottom row. */
    protected abstract int menuSlot(int index);

    protected abstract boolean accepts(int index, ItemStack item);

    protected abstract ItemStack emptyIcon(int index);

    /** Which tab of the item picker to start on for an empty slot. */
    protected abstract ItemCategory firstCategory(int index);

    protected abstract void save(ItemStack[] items);

    /** Whether "fill empty slots" uses this slot. */
    protected boolean canFill(int index) {
        return true;
    }

    // -------------------------------------------------------------------------
    // Items, also used by the menus for a single item
    // -------------------------------------------------------------------------

    final ItemStack get(int index) {
        return items[index];
    }

    final void put(int index, ItemStack item) {
        items[index] = item;
    }

    final int count() {
        return items.length;
    }

    final void fill(ItemStack item) {
        for (int i = 0; i < items.length; i++) {
            if (items[i] == null && canFill(i) && accepts(i, item)) items[i] = item.clone();
        }
    }

    // -------------------------------------------------------------------------
    // Drawing and clicks
    // -------------------------------------------------------------------------

    @Override
    protected void draw() {
        for (int i = 0; i < items.length; i++) {
            int index = i;
            ItemStack item = items[i];
            ItemStack icon = item == null ? emptyIcon(i)
                    : i == selected ? withHint(item, true, "gui.editor.selected-hint")
                    : withHint(item, false, "gui.editor.item-hint");
            set(menuSlot(i), icon, click -> onSlot(index, click));
        }
        set(45, icon(Material.RED_CONCRETE, "gui.editor.cancel"), click -> back());
        set(47, icon(Material.LAVA_BUCKET, "gui.editor.clear"), click -> {
            if (!click.isShiftClick()) return;
            for (int i = 0; i < items.length; i++) items[i] = null;
            selected = NOTHING;
            redraw();
        });
        set(49, icon(Material.LIME_CONCRETE, "gui.editor.save"), click -> escaped());
        set(53, icon(Material.BOOK, "gui.editor.help"), null);
    }

    private void onSlot(int index, ClickType click) {
        ItemStack item = items[index];
        if (selected != NOTHING && items[selected] == null) selected = NOTHING;

        if (click.isShiftClick()) {
            items[index] = null;
            selected = NOTHING;
            redraw();
        } else if (selected == NOTHING) {
            if (item == null) openPicker(index);
            else if (click.isRightClick()) new ItemOptionsMenu(player, this, index).open();
            else {
                selected = index;
                redraw();
            }
        } else if (index == selected) {
            selected = NOTHING;
            new ItemOptionsMenu(player, this, index).open();
        } else {
            ItemStack held = items[selected];
            if (!accepts(index, held)) return;
            if (click.isRightClick() && item == null) {
                items[index] = held.clone(); // stays selected, to place several
            } else if (item == null || accepts(selected, item)) {
                items[index] = held;
                items[selected] = item;
                selected = NOTHING;
            }
            redraw();
        }
    }

    private void openPicker(int index) {
        new ItemPickerMenu(player, this, firstCategory(index), item -> accepts(index, item),
                item -> items[index] = item, this::open).open();
    }

    // -------------------------------------------------------------------------
    // Saving
    // -------------------------------------------------------------------------

    // Escape saves, so pressing it out of habit doesn't lose work. Only the cancel button discards.
    @Override
    protected void escaped() {
        save(items.clone());
        back();
    }

    @Override
    protected void abandoned() {
        save(items.clone());
        super.abandoned();
    }
}
