package net.tutla.pvpPlus.gui.editor;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.gui.menu.Menu;
import net.tutla.pvpPlus.gui.menu.MyKitsMenu;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitLayout;
import net.tutla.pvpPlus.kit.KitLayouts;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;

/** Lets a player move the items of a server kit around. It can only swap slots, not change items. */
public class LayoutEditor extends Menu {
    private static final int NOTHING = -1;

    private final Kit kit;
    private final ItemStack[] items;
    private int[] order; // for each slot, the slot of the kit its item comes from
    private int selected = NOTHING;

    public LayoutEditor(Player player, Kit kit) {
        super(player, null);
        this.kit = kit.copy();
        this.items = KitLayout.read(kit);
        this.order = layouts().getOrder(player, kit);
    }

    private static KitLayouts layouts() {
        return PvpPlus.getInstance().getKitLayouts();
    }

    @Override
    protected Component title() {
        return Messages.get("gui.layout.title", "kit", kit.getName());
    }

    @Override
    protected void draw() {
        for (int i = 0; i < order.length; i++) {
            int index = i;
            ItemStack item = items[order[i]];
            if (!KitLayouts.canMove(i)) {
                if (item != null) set(KitLayout.menuSlot(i), withHint(item, false, "gui.layout.armor-hint"), null);
                continue;
            }
            ItemStack icon = item == null ? emptyIcon(i)
                    : i == selected ? withHint(item, true, "gui.layout.selected-hint")
                    : withHint(item, false, "gui.layout.item-hint");
            set(KitLayout.menuSlot(i), icon, click -> onSlot(index));
        }
        set(45, icon(Material.RED_CONCRETE, "gui.editor.cancel"), click -> back());
        set(47, icon(Material.CLOCK, "gui.layout.reset"), click -> {
            order = KitLayouts.defaultOrder();
            selected = NOTHING;
            redraw();
        });
        set(49, icon(Material.LIME_CONCRETE, "gui.editor.save"), click -> escaped());
    }

    private static ItemStack emptyIcon(int index) {
        if (index == KitLayout.OFFHAND) return icon(Material.YELLOW_STAINED_GLASS_PANE, "gui.editor.empty-offhand");
        return index < 9
                ? icon(Material.WHITE_STAINED_GLASS_PANE, "gui.layout.empty-hotbar")
                : icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "gui.layout.empty");
    }

    private void onSlot(int index) {
        if (selected == NOTHING) {
            if (items[order[index]] == null) return;
            selected = index;
        } else {
            int moved = order[selected];
            order[selected] = order[index];
            order[index] = moved;
            selected = NOTHING;
        }
        redraw();
    }

    // -------------------------------------------------------------------------
    // Saving
    // -------------------------------------------------------------------------

    private void save() {
        if (Arrays.equals(order, layouts().getOrder(player, kit))) return;
        boolean saved = layouts().setOrder(player, kit, order.clone());
        Messages.send(player, saved ? "success.layout-saved" : "error.kit-not-saved", "kit", kit.getName());
    }

    @Override
    protected void escaped() {
        save();
        back();
    }

    @Override
    protected void abandoned() {
        save();
    }

    @Override
    protected void back() {
        leave(() -> MyKitsMenu.chooseLayout(player));
    }
}
