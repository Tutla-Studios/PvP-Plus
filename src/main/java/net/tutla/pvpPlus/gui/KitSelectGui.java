package net.tutla.pvpPlus.gui;

import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.gui.menu.KitViewMenu;
import net.tutla.pvpPlus.PvpPlus;
import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlMenus;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public class KitSelectGui {

    private static final int PAGE_SIZE = 45; // 5 rows of 9, bottom row for navigation

    public static void open(Player player, KitManager kitManager, int page, Consumer<Kit> onSelect) {
        List<Kit> kits = new ArrayList<>(kitManager.getServerKits());
        kits.sort(Comparator.comparing(Kit::getName));
        if (PlayerKits.isEnabled()) {
            for (Kit kit : PvpPlus.getInstance().getPlayerKits().list(player)) if (kit.hasItems()) kits.add(kit);
        }
        openFrom(player, kits, page, onSelect);
    }

    public static void openFrom(Player player, List<Kit> kits, int page, Consumer<Kit> onSelect) {
        if (CtmlFiles.useScreens() && CtmlMenus.openKitSelect(player, kits, onSelect)) return;

        int totalPages = Math.max(1, (int) Math.ceil(kits.size() / (double) PAGE_SIZE));
        page = Math.max(0, Math.min(page, totalPages - 1));

        Inventory inv = Bukkit.createInventory(null, 54,
                Messages.get("gui.kit-select.title", "page", page + 1, "pages", totalPages));

        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && (start + i) < kits.size(); i++) {
            Kit kit = kits.get(start + i);
            ItemStack icon = kit.hasIcon()
                    ? kit.getIcon().clone()
                    : new ItemStack(Material.IRON_SWORD);
            ItemMeta meta = icon.getItemMeta();
            meta.displayName(Messages.get("gui.kit-select.name", "kit", kit.getName()));
            meta.lore(lore(kit));
            icon.setItemMeta(meta);
            inv.setItem(i, icon);
        }

        // Navigation row (row 6)
        if (page > 0) {
            inv.setItem(45, makeNavItem(Material.ARROW, "gui.previous"));
        }
        if (page < totalPages - 1) {
            inv.setItem(53, makeNavItem(Material.ARROW, "gui.next"));
        }
        inv.setItem(49, makeNavItem(Material.BARRIER, "gui.close"));

        player.openInventory(inv);
        GuiManager.register(player, new KitSelectGuiHandler(kits, page, totalPages, onSelect));
    }

    private static List<Component> lore(Kit kit) {
        List<Component> lore = new ArrayList<>();
        if (kit.isPlayerMade()) lore.add(Messages.get("gui.kit-select.own"));
        lore.addAll(Messages.getLines("gui.kit-select.lore", "rounds", kit.getDefaultRounds()));
        lore.add(Messages.get("gui.kit-select.view-hint"));
        return lore;
    }

    private static ItemStack makeNavItem(Material mat, String namePath) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.get(namePath));
        item.setItemMeta(meta);
        return item;
    }

    // Handler stored by GuiManager, called on click
    public record KitSelectGuiHandler(
            List<Kit> kits, int page, int totalPages,
            Consumer<Kit> onSelect
    ) implements GuiHandler {
        @Override
        public void onClick(InventoryClickEvent event) {
            event.setCancelled(true);
            Player player = (Player) event.getWhoClicked();
            int slot = event.getRawSlot();

            if (slot == 49) { player.closeInventory(); return; }
            if (slot == 45 && page > 0) {
                KitSelectGui.openFrom(player, kits, page - 1, onSelect); return;
            }
            if (slot == 53 && page < totalPages - 1) {
                KitSelectGui.openFrom(player, kits, page + 1, onSelect); return;
            }

            if (slot < 0 || slot >= PAGE_SIZE) return;
            int kitIndex = page * PAGE_SIZE + slot;
            if (kitIndex < kits.size()) {
                if (event.isRightClick()) {
                    new KitViewMenu(player, kits.get(kitIndex), () -> openFrom(player, kits, page, onSelect)).open();
                    return;
                }
                onSelect.accept(kits.get(kitIndex));
            }
        }
    }
}