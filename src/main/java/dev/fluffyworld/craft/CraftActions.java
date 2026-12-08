package dev.fluffyworld.craft;

import dev.fluffyworld.FluffyCrafting;
import org.bukkit.entity.Player;

public final class CraftActions {

    private final FluffyCrafting plugin;

    public CraftActions(FluffyCrafting plugin) {
        this.plugin = plugin;
    }

    public void run(Player player, String id) {
        Actions.run(player, plugin.getConfig().getStringList("actions." + id), plugin.placeholders());
    }
}
