package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.kit.KitLayout;
import net.tutla.pvpPlus.kit.KitRules;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Shows everything in a kit. */
public class KitViewMenu extends Menu {
    private final Kit kit;
    private final Runnable back;

    /** back opens the menu to return to, or is null to just close. */
    public KitViewMenu(Player player, Kit kit, Runnable back) {
        super(player, null);
        this.kit = kit.copy();
        this.back = back;
    }

    @Override
    protected Component title() {
        return Messages.get("gui.kit-view.title", "kit", kit.getName());
    }

    @Override
    protected void draw() {
        ItemStack[] items = KitLayout.read(kit);
        for (int i = 0; i < items.length; i++) {
            ItemStack item = items[i];
            if (item == null) continue;
            if (KitRules.isShulker(item.getType())) {
                set(KitLayout.menuSlot(i), withHint(item, false, "gui.kit-view.shulker-hint"),
                        click -> new ShulkerViewMenu(player, this, item).open());
            } else {
                set(KitLayout.menuSlot(i), item, null);
            }
        }
        set(45, icon(kit.hasIcon() ? kit.getIcon() : new ItemStack(Material.IRON_SWORD), "gui.kit-view.info",
                "kit", kit.getName(), "rounds", kit.getDefaultRounds(), "owner", ownerName()), null);
        set(49, icon(Material.BARRIER, back == null ? "gui.close" : "gui.back"), click -> back());
    }

    private Object ownerName() {
        if (kit.getOwner() == null) return Messages.get("gui.kit-view.owner-server");
        String name = Bukkit.getOfflinePlayer(kit.getOwner()).getName();
        return name != null ? name : kit.getOwner();
    }

    @Override
    protected void back() {
        if (back == null) player.closeInventory();
        else leave(back);
    }

    private static class ShulkerViewMenu extends Menu {
        private final ItemStack shulker;

        ShulkerViewMenu(Player player, Menu parent, ItemStack shulker) {
            super(player, parent);
            this.shulker = shulker;
        }

        @Override
        protected Component title() {
            return Messages.get("gui.kit-view.shulker-title");
        }

        @Override
        protected void draw() {
            ItemStack[] contents = KitRules.readShulker(shulker);
            for (int i = 0; i < contents.length; i++) {
                if (contents[i] != null) set(i, contents[i], null);
            }
            set(49, icon(Material.BARRIER, "gui.back"), click -> back());
        }
    }
}
