package net.tutla.pvpPlus.gui.menu;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A menu with a list in the middle. The rows above it and most of the bottom row are free. */
public abstract class PagedMenu extends Menu {
    /** The icon is only made when its page is shown. */
    public record Entry(Supplier<ItemStack> icon, Consumer<ClickType> action) {}

    protected int page = 0;

    protected PagedMenu(Player player, Menu parent) {
        super(player, parent);
    }

    protected abstract List<Entry> entries();

    /** How many rows above the list are free. */
    protected int headerRows() {
        return 1;
    }

    /** Draws the slots around the list. */
    protected abstract void drawButtons();

    @Override
    protected final void draw() {
        List<Entry> entries = entries();
        int first = headerRows() * 9;
        int perPage = 45 - first;
        int pages = Math.max(1, Math.ceilDiv(entries.size(), perPage));
        page = Math.clamp(page, 0, pages - 1);
        for (int i = 0; i < perPage && page * perPage + i < entries.size(); i++) {
            Entry entry = entries.get(page * perPage + i);
            set(first + i, entry.icon().get(), entry.action());
        }
        if (page > 0) set(45, icon(Material.ARROW, "gui.previous"), click -> turn(-1));
        if (page < pages - 1) set(53, icon(Material.ARROW, "gui.next"), click -> turn(1));
        set(49, icon(Material.BARRIER, "gui.back"), click -> back());
        drawButtons();
    }

    private void turn(int by) {
        page += by;
        redraw();
    }
}
