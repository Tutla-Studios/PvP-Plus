package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlMenus;
import net.tutla.pvpPlus.gui.editor.ItemCategory;
import net.tutla.pvpPlus.gui.editor.ItemPickerMenu;
import net.tutla.pvpPlus.gui.editor.KitContentsEditor;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Rounds, icon and the way into the contents editor. The actions are shared with the CTML version. */
public class KitSettingsMenu extends Menu {
    private final Kit kit;

    private KitSettingsMenu(Player player, Kit kit) {
        super(player, null);
        this.kit = kit;
    }

    public static void show(Player player, Kit kit) {
        if (!PlayerKits.checkAccess(player)) return;
        if (!PvpPlus.getInstance().getPlayerKits().exists(player, kit)) {
            MyKitsMenu.show(player);
            return;
        }
        if (CtmlFiles.useScreens() && CtmlMenus.openKitSettings(player, kit)) return;
        new KitSettingsMenu(player, kit).open();
    }

    @Override
    protected Component title() {
        return Messages.get("gui.kit-settings.title", "kit", kit.getName());
    }

    @Override
    protected void draw() {
        set(4, icon(Material.NAME_TAG, "gui.kit-settings.name", "kit", kit.getName()), null);
        set(19, icon(Material.CHEST, "gui.kit-settings.contents"), click -> leave(() -> editContents(player, kit)));
        set(21, icon(Material.PAPER, "gui.kit-settings.rounds", "rounds", kit.getDefaultRounds()), click -> {
            addRounds(player, kit, (click.isRightClick() ? -1 : 1) * (click.isShiftClick() ? 5 : 1));
            redraw();
        });
        set(23, icon(kit.hasIcon() ? kit.getIcon() : new ItemStack(Material.IRON_SWORD), "gui.kit-settings.icon"),
                click -> leave(() -> chooseIcon(player, kit)));
        set(25, icon(Material.SPYGLASS, "gui.kit-settings.view"), click -> leave(() -> view(player, kit)));
        set(49, icon(Material.BARRIER, "gui.back"), click -> back());
    }

    @Override
    protected void back() {
        leave(() -> MyKitsMenu.show(player));
    }

    // -------------------------------------------------------------------------
    // Actions
    // -------------------------------------------------------------------------

    public static void editContents(Player player, Kit kit) {
        new KitContentsEditor(player, kit).open();
    }

    public static void view(Player player, Kit kit) {
        new KitViewMenu(player, kit, () -> show(player, kit)).open();
    }

    public static void addRounds(Player player, Kit kit, int delta) {
        kit.setDefaultRounds(Math.clamp(kit.getDefaultRounds() + delta, 1, 99));
        save(player, kit);
    }

    public static void chooseIcon(Player player, Kit kit) {
        new ItemPickerMenu(player, null, ItemCategory.WEAPONS, item -> true, item -> {
            item.setAmount(1);
            kit.setIcon(item);
            save(player, kit);
        }, () -> show(player, kit)).open();
    }

    public static void save(Player player, Kit kit) {
        PlayerKits kits = PvpPlus.getInstance().getPlayerKits();
        if (!kits.exists(player, kit)) return; // deleted in the meantime
        if (!kits.save(kit)) Messages.send(player, "error.kit-not-saved");
    }
}
