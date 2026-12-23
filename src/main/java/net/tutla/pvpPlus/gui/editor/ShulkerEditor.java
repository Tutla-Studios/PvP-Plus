package net.tutla.pvpPlus.gui.editor;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.gui.menu.Menu;
import net.tutla.pvpPlus.kit.KitRules;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Edits what is inside a shulker box that is an item in another editor. */
public class ShulkerEditor extends ItemGridEditor {
    private final ItemGridEditor outer;
    private final int outerIndex;

    ShulkerEditor(Player player, Menu parent, ItemGridEditor outer, int outerIndex) {
        super(player, parent, KitRules.readShulker(outer.get(outerIndex)));
        this.outer = outer;
        this.outerIndex = outerIndex;
    }

    @Override
    protected Component title() {
        return Messages.get("gui.editor.shulker-title");
    }

    @Override
    protected int menuSlot(int index) {
        return index;
    }

    @Override
    protected boolean accepts(int index, ItemStack item) {
        return !KitRules.isShulker(item.getType());
    }

    @Override
    protected ItemStack emptyIcon(int index) {
        return icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "gui.editor.empty");
    }

    @Override
    protected ItemCategory firstCategory(int index) {
        return ItemCategory.ESSENTIALS;
    }

    @Override
    protected void save(ItemStack[] items) {
        outer.put(outerIndex, KitRules.writeShulker(outer.get(outerIndex), items));
    }
}
