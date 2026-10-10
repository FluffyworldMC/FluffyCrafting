package dev.fluffyworld.database;

import dev.fluffyworld.FluffyCrafting;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class DatabaseListener implements Listener {

    private final FluffyCrafting plugin;

    public DatabaseListener(FluffyCrafting plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.crafted().request(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.crafted().forget(event.getPlayer().getUniqueId());
    }
}
