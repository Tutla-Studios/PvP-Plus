package net.tutla.pvpPlus.gui.editor;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.gui.menu.KitSettingsMenu;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitLayout;
import net.tutla.pvpPlus.kit.KitRules;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class KitContentsEditor extends ItemGridEditor {
    // In the order kits store armor
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

    private final Kit kit;

    public KitContentsEditor(Player player, Kit kit) {
        super(player, null, KitLayout.read(kit));
        this.kit = kit;
    }

    @Override
    protected Component title() {
        return Messages.get("gui.editor.title", "kit", kit.getName());
    }

    @Override
    protected int menuSlot(int index) {
        return KitLayout.menuSlot(index);
    }

    private static boolean isArmorSlot(int index) {
        return index >= KitLayout.STORAGE && index < KitLayout.OFFHAND;
    }

    @Override
    protected boolean accepts(int index, ItemStack item) {
        return !isArmorSlot(index) || item.getType().getEquipmentSlot() == ARMOR[index - KitLayout.STORAGE];
    }

    @Override
    protected boolean canFill(int index) {
        return index < KitLayout.STORAGE;
    }

    @Override
    protected ItemStack emptyIcon(int index) {
        if (index < 9) return icon(Material.WHITE_STAINED_GLASS_PANE, "gui.editor.empty-hotbar");
        if (index < KitLayout.STORAGE) return icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "gui.editor.empty");
        if (index == KitLayout.OFFHAND) return icon(Material.YELLOW_STAINED_GLASS_PANE, "gui.editor.empty-offhand");
        return icon(Material.LIGHT_BLUE_STAINED_GLASS_PANE, switch (ARMOR[index - KitLayout.STORAGE]) {
            case FEET -> "gui.editor.empty-boots";
            case LEGS -> "gui.editor.empty-leggings";
            case CHEST -> "gui.editor.empty-chestplate";
            default -> "gui.editor.empty-helmet";
        });
    }

    @Override
    protected ItemCategory firstCategory(int index) {
        return isArmorSlot(index) ? ItemCategory.ARMOR : ItemCategory.KIT_GEAR;
    }

    @Override
    protected void save(ItemStack[] items) {
        KitLayout.write(kit, items);
        KitRules.clean(kit);
        KitSettingsMenu.save(player, kit);
    }

    @Override
    protected void back() {
        leave(() -> KitSettingsMenu.show(player, kit));
    }
}
