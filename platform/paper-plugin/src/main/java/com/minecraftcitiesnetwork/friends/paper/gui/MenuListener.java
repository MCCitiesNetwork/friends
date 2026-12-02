package com.minecraftcitiesnetwork.friends.paper.gui;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

/** Stops items being taken from or put into a Friends menu, and runs the clicked slot's action. */
public final class MenuListener implements Listener {

    private final Menus menus;

    public MenuListener(@NotNull Menus menus) {
        this.menus = menus;
    }

    @EventHandler
    public void onClick(@NotNull InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof Menu menu)) {
            return;
        }
        // Cancelled for both inventories: a shift-click in the player's own would move items in.
        event.setCancelled(true);
        if (event.getRawSlot() >= 0 && event.getRawSlot() < MenuLayout.SIZE) {
            menu.click(event.getRawSlot(), event.getClick());
        }
    }

    @EventHandler
    public void onDrag(@NotNull InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof Menu) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        this.menus.forget(event.getPlayer().getUniqueId());
    }
}
