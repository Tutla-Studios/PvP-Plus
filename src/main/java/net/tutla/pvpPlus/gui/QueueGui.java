package net.tutla.pvpPlus.gui;

import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.gui.menu.CustomQueueMenu;
import net.tutla.pvpPlus.gui.menu.KitViewMenu;
import net.tutla.pvpPlus.PvpPlus;
import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.queue.QueueManager;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlMenus;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class QueueGui {
    private static final int MAX_KITS = 45;

    public static void open(Player player, QueueManager queueManager, KitManager kitManager) {
        queueManager.checkAndLeave(player);
        if (CtmlFiles.useScreens() && CtmlMenus.openQueue(player, queueManager, kitManager)) return;

        List<Kit> kits = new ArrayList<>(kitManager.getServerKits());
        kits.sort(Comparator.comparing(Kit::getName));
        if (kits.size() > MAX_KITS) kits = kits.subList(0, MAX_KITS);
        boolean custom = PlayerKits.isEnabled();
        int size = Math.max(9, (int)(Math.ceil((kits.size() + (custom ? 1 : 0)) / 9.0)) * 9);
        Inventory inv = Bukkit.createInventory(null, Math.min(54, size),
                Messages.get("gui.queue.title"));

        for (int i = 0; i < kits.size(); i++) {
            Kit kit = kits.get(i);
            int queueSize = queueManager.getQueueSize(kit.getName());
            boolean waiting = queueSize > 0;

            ItemStack icon = kit.hasIcon()
                    ? kit.getIcon().clone() : new ItemStack(Material.IRON_SWORD);
            icon.setAmount(Math.max(1, queueSize));

            ItemMeta meta = icon.getItemMeta();
            meta.displayName(Messages.get("gui.queue.name", "kit", kit.getName()));
            List<Component> lore = new ArrayList<>(Messages.getLines(
                    waiting ? "gui.queue.lore-waiting" : "gui.queue.lore-empty",
                    "count", queueSize, "rounds", kit.getDefaultRounds()));
            lore.add(Messages.get("gui.kit-select.view-hint"));
            meta.lore(lore);

            // Enchant glow if someone is waiting
            if (waiting) {
                meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }

            icon.setItemMeta(meta);
            inv.setItem(i, icon);
        }

        if (custom) inv.setItem(kits.size(), makeCustomItem());

        player.openInventory(inv);
        GuiManager.register(player, new QueueGuiHandler(kits, custom, queueManager, kitManager));
    }

    private static ItemStack makeCustomItem() {
        int waiting = PvpPlus.getInstance().getCustomQueue().size();
        ItemStack item = new ItemStack(Material.CRAFTING_TABLE, Math.clamp(waiting, 1, 64));
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.get("gui.queue.custom-name"));
        meta.lore(Messages.getLines("gui.queue.custom-lore", "count", waiting));
        if (waiting > 0) meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
        return item;
    }

    public static void join(Player player, Kit kit, QueueManager queueManager) {
        var result = queueManager.joinQueue(player, kit);
        switch (result) {
            case JOINED -> Messages.send(player, "success.queue-joined", "kit", kit.getName());
            case ALREADY_IN_QUEUE -> Messages.send(player, "error.already-in-queue");
            case IN_FIGHT -> Messages.send(player, "error.in-fight");
            case NO_KIT -> Messages.send(player, "error.not-found",
                    "type", Messages.get("words.kit"), "name", kit.getName());
        }
    }

    public record QueueGuiHandler(
            List<Kit> kits, boolean custom, QueueManager queueManager, KitManager kitManager
    ) implements GuiHandler {
        @Override
        public void onClick(InventoryClickEvent event) {
            event.setCancelled(true);
            Player player = (Player) event.getWhoClicked();
            int slot = event.getRawSlot();
            if (custom && slot == kits.size()) {
                CustomQueueMenu.show(player);
                return;
            }
            if (slot < 0 || slot >= kits.size()) return;
            Kit kit = kits.get(slot);
            if (event.isRightClick()) {
                new KitViewMenu(player, kit, () -> open(player, queueManager, kitManager)).open();
                return;
            }
            player.closeInventory();
            join(player, kit, queueManager);
        }
    }
}
