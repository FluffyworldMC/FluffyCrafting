package dev.fluffyworld.craft;

import dev.fluffyworld.hook.PlaceholderHook;
import dev.fluffyworld.util.Tasks;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public final class Actions {

    private Actions() {
    }

    public static void run(Player player, List<String> actions, PlaceholderHook placeholders) {
        if (actions == null) {
            return;
        }
        for (String action : actions) {
            if (action == null || action.isBlank()) {
                continue;
            }
            dispatch(player, action.trim(), placeholders);
        }
    }

    private static void dispatch(Player player, String action, PlaceholderHook placeholders) {
        boolean console = true;
        String command = action;
        String lower = action.toLowerCase(Locale.ROOT);
        if (lower.startsWith("[console]")) {
            command = action.substring("[console]".length()).trim();
        } else if (lower.startsWith("[player]")) {
            console = false;
            command = action.substring("[player]".length()).trim();
        } else if (lower.startsWith("console_command:")) {
            command = action.substring("console_command:".length()).trim();
        } else if (lower.startsWith("player_command:")) {
            console = false;
            command = action.substring("player_command:".length()).trim();
        }
        command = command.replace("%player%", player.getName());
        command = placeholders.apply(player, command);
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        if (command.isBlank()) {
            return;
        }
        String finalCommand = command;
        if (console) {
            Tasks.runGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCommand));
        } else {
            Tasks.runPlayer(player, () -> player.performCommand(finalCommand));
        }
    }
}
