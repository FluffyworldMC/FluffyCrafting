package dev.fluffyworld.menu;

import dev.fluffyworld.FluffyCrafting;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class MenuListener implements Listener {

    private final FluffyCrafting plugin;

    public MenuListener(FluffyCrafting plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        plugin.menus().click(event);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        plugin.menus().drag(event);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        plugin.menus().close(event);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.menus().forgetEditor(event.getPlayer());
    }
}
