package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.ctml.CtmlMenus;
import net.tutla.pvpPlus.gui.GuiHandler;
import net.tutla.pvpPlus.gui.GuiManager;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A six-row inventory menu. Everything in it is a picture: all clicks are cancelled, so items never
 * move, and a click only runs the action of its slot. Closing a menu goes back to the one it came from.
 */
public abstract class Menu implements GuiHandler {
    protected static final int SIZE = 54;

    protected final Player player;
    /** The menu this one was opened from, or null. */
    protected final Menu parent;

    private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();
    private Inventory inventory;
    private boolean leaving;

    protected Menu(Player player, Menu parent) {
        this.player = player;
        this.parent = parent;
    }

    protected abstract Component title();

    protected abstract void draw();

    public final void open() {
        leaving = false;
        if (CtmlFiles.isInstalled()) CtmlMenus.close(player);
        inventory = Bukkit.createInventory(null, SIZE, title());
        redraw();
        player.openInventory(inventory);
        if (inventory.equals(player.getOpenInventory().getTopInventory())) GuiManager.register(player, this);
    }

    public final void redraw() {
        actions.clear();
        inventory.clear();
        draw();
    }

    protected final void set(int slot, ItemStack icon, Consumer<ClickType> action) {
        inventory.setItem(slot, icon);
        if (action != null) actions.put(slot, action);
    }

    // -------------------------------------------------------------------------
    // Leaving
    // -------------------------------------------------------------------------

    /** Where the back button and the escape key lead. */
    protected void back() {
        if (parent != null) parent.open();
        else player.closeInventory();
    }

    /** The player pressed escape. */
    protected void escaped() {
        back();
    }

    /** The menu was closed by something else: the player quit, was teleported or their fight started. */
    protected void abandoned() {
        if (parent != null) parent.abandoned();
    }

    /** Runs the action, which usually opens another menu, and closes this one if it is still open. */
    protected final void leave(Runnable action) {
        leaving = true;
        action.run();
        if (GuiManager.isOpen(player, this)) player.closeInventory();
    }

    @Override
    public final void onClose(InventoryCloseEvent event) {
        if (leaving) return;
        switch (event.getReason()) {
            case OPEN_NEW -> {}
            case PLAYER -> later(() -> {
                if (player.isOnline() && !GuiManager.hasMenu(player)) escaped();
            });
            default -> abandoned();
        }
    }

    @Override
    public final void onClick(InventoryClickEvent event) {
        event.setCancelled(true);
        ClickType click = event.getClick();
        if (click != ClickType.LEFT && click != ClickType.RIGHT
                && click != ClickType.SHIFT_LEFT && click != ClickType.SHIFT_RIGHT) return;
        Consumer<ClickType> action = actions.get(event.getRawSlot());
        if (action == null) return;
        // Inventories can't safely be opened or closed while the click is being handled
        later(() -> {
            if (GuiManager.isOpen(player, this)) action.accept(click);
        });
    }

    private static void later(Runnable action) {
        Bukkit.getScheduler().runTask(PvpPlus.getInstance(), action);
    }

    // -------------------------------------------------------------------------
    // Icons
    // -------------------------------------------------------------------------

    /** An icon with a message as its text: the first line is the name, the rest is the lore. */
    protected static ItemStack icon(Material material, String path, Object... placeholders) {
        return icon(new ItemStack(material), path, placeholders);
    }

    protected static ItemStack icon(ItemStack base, String path, Object... placeholders) {
        ItemStack icon = base.clone();
        ItemMeta meta = icon.getItemMeta();
        List<Component> lines = lines(path, placeholders);
        meta.displayName(lines.isEmpty() ? Component.empty() : lines.getFirst());
        if (lines.size() > 1) meta.lore(lines.subList(1, lines.size()));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        icon.setItemMeta(meta);
        return icon;
    }

    /** A copy of the item with extra lines below its own lore. */
    protected static ItemStack withHint(ItemStack item, boolean glint, String path, Object... placeholders) {
        ItemStack icon = item.clone();
        ItemMeta meta = icon.getItemMeta();
        List<Component> lore = new ArrayList<>();
        if (meta.lore() != null) lore.addAll(meta.lore());
        lore.addAll(lines(path, placeholders));
        meta.lore(lore);
        if (glint) meta.setEnchantmentGlintOverride(true);
        icon.setItemMeta(meta);
        return icon;
    }

    private static List<Component> lines(String path, Object... placeholders) {
        return Messages.getLines(path, placeholders).stream()
                .map(line -> line.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE))
                .toList();
    }
}
