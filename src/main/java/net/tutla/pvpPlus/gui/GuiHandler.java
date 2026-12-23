package net.tutla.pvpPlus.gui;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

public interface GuiHandler {
    void onClick(InventoryClickEvent event);

    default void onClose(InventoryCloseEvent event) {}
}
