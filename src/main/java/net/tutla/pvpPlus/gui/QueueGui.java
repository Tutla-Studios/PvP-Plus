package net.tutla.pvpPlus.gui;

import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.kit.PlayerKits;
import net.tutla.pvpPlus.gui.menu.CustomQueueMenu;
import net.tutla.pvpPlus.gui.menu.KitViewMenu;
import net.tutla.pvpPlus.PvpPlus;
import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.queue.QueueManager;
import net.tutla.pvpPlus.rating.League;
import net.tutla.pvpPlus.rating.RankedManager;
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
    // Slots in the bottom row, which is only there for ranked and the tabs
    private static final int NORMAL_TAB = 3, RATING = 4, RANKED_TAB = 5;

    public static void open(Player player, QueueManager queueManager, KitManager kitManager) {
        PvpPlus plugin = PvpPlus.getInstance();
        boolean ranked = queueManager == plugin.getRankedQueue();
        if (ranked && !RankedManager.checkAccess(player)) return;
        plugin.leaveKitQueues(player);
        if (CtmlFiles.useScreens() && CtmlMenus.openQueue(player, queueManager, kitManager)) return;

        List<Kit> kits = new ArrayList<>(kitManager.getServerKits());
        kits.sort(Comparator.comparing(Kit::getName));
        boolean custom = PlayerKits.isEnabled() && !ranked;
        boolean bottomRow = ranked || hasTabs();
        int maxKits = custom && bottomRow ? MAX_KITS - 1 : MAX_KITS; // the custom queue needs a slot too
        if (kits.size() > maxKits) kits = kits.subList(0, maxKits);
        int listSize = Math.max(9, (int)(Math.ceil((kits.size() + (custom ? 1 : 0)) / 9.0)) * 9);
        Inventory inv = Bukkit.createInventory(null, listSize + (bottomRow ? 9 : 0),
                Messages.get(ranked ? "gui.queue.ranked-title" : "gui.queue.title"));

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
            if (ranked) lore.addAll(Messages.getLines("gui.queue.ranked-lore", "elo", plugin.getRankedManager()
                    .describe(plugin.getRankedManager().eloOrStart(player.getUniqueId(), kit.getName()), kit.getName())));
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

        if (ranked) inv.setItem(listSize + RATING, makeRatingItem(player));
        if (hasTabs()) {
            inv.setItem(listSize + NORMAL_TAB, makeTab(Material.IRON_SWORD, "gui.queue.tab-normal", !ranked));
            inv.setItem(listSize + RANKED_TAB, makeTab(Material.DIAMOND_SWORD, "gui.queue.tab-ranked", ranked));
        }

        player.openInventory(inv);
        GuiManager.register(player, new QueueGuiHandler(kits, custom, listSize, queueManager, kitManager));
    }

    /** Whether the queue menu lets players switch between the normal and ranked queue. */
    public static boolean hasTabs() {
        return RankedManager.isEnabled()
                && PvpPlus.getInstance().getPluginConfig().getBoolean(ConfigSetting.RANKED_TAB);
    }

    private static ItemStack makeTab(Material material, String path, boolean active) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.get(path));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        if (active) meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
        return item;
    }

    /** The player's average Elo, with the icon of their league. */
    private static ItemStack makeRatingItem(Player player) {
        RankedManager rankedManager = PvpPlus.getInstance().getRankedManager();
        Integer elo = rankedManager.elo(player.getUniqueId(), null);
        League.Step league = elo == null ? null : rankedManager.league(elo, null);
        ItemStack item = new ItemStack(league == null ? Material.PAPER : league.league().icon());
        ItemMeta meta = item.getItemMeta();
        if (elo == null) {
            meta.displayName(Messages.get("gui.queue.unrated"));
        } else {
            meta.displayName(Messages.get("gui.queue.rating", "elo", elo));
            if (league != null) meta.lore(Messages.getLines("gui.queue.rating-league", "league", league.display()));
        }
        item.setItemMeta(meta);
        return item;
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

    /** Returns whether the player is in the queue now. */
    public static boolean join(Player player, Kit kit, QueueManager queueManager) {
        var result = queueManager.joinQueue(player, kit);
        switch (result) {
            case JOINED -> Messages.send(player, queueManager.joinedMessage(), "kit", kit.getName());
            case ALREADY_IN_QUEUE -> Messages.send(player, "error.already-in-queue");
            case IN_FIGHT -> Messages.send(player, "error.in-fight");
            case NO_KIT -> Messages.send(player, "error.not-found",
                    "type", Messages.get("words.kit"), "name", kit.getName());
            case UNAVAILABLE -> {} // they were told why
        }
        return result == QueueManager.JoinResult.JOINED;
    }

    public record QueueGuiHandler(
            List<Kit> kits, boolean custom, int listSize, QueueManager queueManager, KitManager kitManager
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
            if (hasTabs() && slot == listSize + NORMAL_TAB) {
                open(player, PvpPlus.getInstance().getQueueManager(), kitManager);
                return;
            }
            if (hasTabs() && slot == listSize + RANKED_TAB) {
                open(player, PvpPlus.getInstance().getRankedQueue(), kitManager);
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
