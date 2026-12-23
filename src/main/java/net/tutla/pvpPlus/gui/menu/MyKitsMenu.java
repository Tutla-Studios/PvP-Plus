package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlMenus;
import net.tutla.pvpPlus.gui.KitSelectGui;
import net.tutla.pvpPlus.gui.editor.LayoutEditor;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A player's own kits. The actions are shared with the CTML version. */
public class MyKitsMenu extends PagedMenu {

    private MyKitsMenu(Player player) {
        super(player, null);
    }

    public static void show(Player player) {
        if (!PlayerKits.checkAccess(player)) return;
        if (CtmlFiles.useScreens() && CtmlMenus.openMyKits(player)) return;
        new MyKitsMenu(player).open();
    }

    @Override
    protected Component title() {
        return Messages.get("gui.my-kits.title");
    }

    @Override
    protected List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (Kit kit : kits().list(player)) {
            entries.add(new Entry(
                    () -> icon(kit.hasIcon() ? kit.getIcon() : new ItemStack(Material.IRON_SWORD),
                            "gui.my-kits.kit", "kit", kit.getName(), "rounds", kit.getDefaultRounds()),
                    click -> {
                        switch (click) {
                            case RIGHT -> leave(() -> view(player, kit));
                            case SHIFT_LEFT -> leave(() -> duplicate(player, kit));
                            case SHIFT_RIGHT -> leave(() -> askDelete(player, kit));
                            default -> leave(() -> KitSettingsMenu.show(player, kit));
                        }
                    }));
        }
        return entries;
    }

    @Override
    protected void drawButtons() {
        set(4, icon(Material.BOOK, "gui.my-kits.info", "count", kits().list(player).size(), "max", max()), null);
        set(47, icon(Material.LIME_DYE, "gui.my-kits.new"), click -> leave(() -> createEmpty(player)));
        set(50, icon(Material.COMPASS, "gui.my-kits.layouts"), click -> leave(() -> chooseLayout(player)));
        set(51, icon(Material.CHEST, "gui.my-kits.copy"), click -> leave(() -> chooseCopy(player)));
    }

    // -------------------------------------------------------------------------
    // Actions
    // -------------------------------------------------------------------------

    private static PlayerKits kits() {
        return PvpPlus.getInstance().getPlayerKits();
    }

    public static int max() {
        return PvpPlus.getInstance().getPluginConfig().getInt(ConfigSetting.CUSTOM_KITS_MAX);
    }

    public static void view(Player player, Kit kit) {
        new KitViewMenu(player, kit, () -> show(player)).open();
    }

    public static void createEmpty(Player player) {
        create(player, kits().freeName(player, "kit"), null);
    }

    public static void duplicate(Player player, Kit kit) {
        create(player, kits().freeName(player, kit.getName()), kit);
    }

    /** Lets the player pick a server kit, or one of their own, to start from. */
    public static void chooseCopy(Player player) {
        KitSelectGui.open(player, PvpPlus.getInstance().getKitManager(), 0, kit -> duplicate(player, kit));
    }

    /** Lets the player pick a server kit to rearrange. */
    public static void chooseLayout(Player player) {
        if (!PlayerKits.checkAccess(player)) return;
        List<Kit> kits = new ArrayList<>(PvpPlus.getInstance().getKitManager().getServerKits());
        kits.sort(Comparator.comparing(Kit::getName));
        KitSelectGui.openFrom(player, kits, 0, kit -> new LayoutEditor(player, kit).open());
    }

    public static void create(Player player, String name, Kit source) {
        if (!PlayerKits.checkAccess(player)) return;
        PlayerKits.Result result = kits().create(player, name, source);
        report(player, result, name);
        if (result == PlayerKits.Result.DONE) {
            Messages.send(player, "success.custom-kit-created", "kit", name);
            KitSettingsMenu.show(player, kits().get(player, name));
        }
    }

    public static void askDelete(Player player, Kit kit) {
        new ConfirmMenu(player, kit, () -> {
            if (kits().delete(player, kit)) {
                Messages.send(player, "success.deleted", "type", Messages.get("words.kit"), "name", kit.getName());
            } else {
                Messages.send(player, "error.kit-not-saved");
            }
        }, () -> show(player)).open();
    }

    /** Explains why a kit couldn't be created or renamed. */
    public static void report(Player player, PlayerKits.Result result, String name) {
        switch (result) {
            case DONE -> {}
            case BAD_NAME -> Messages.send(player, "error.invalid-value",
                    "value", name, "expected", "1-16 of A-Z a-z 0-9 _ -");
            case EXISTS -> Messages.send(player, "error.already-exists", "type", Messages.get("words.kit"), "name", name);
            case LIMIT -> Messages.send(player, "error.kit-limit", "max", max());
            case NOT_FOUND -> Messages.send(player, "error.not-found", "type", Messages.get("words.kit"), "name", name);
            case NOT_SAVED -> Messages.send(player, "error.kit-not-saved");
        }
    }
}
