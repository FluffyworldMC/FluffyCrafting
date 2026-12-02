package dev.fluffyworld.hook;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class PlaceholderHook {

    private final Logger logger;
    private final boolean enabled;
    private final Method setPlaceholders;

    public PlaceholderHook(Logger logger) {
        this.logger = logger;
        Plugin plugin = Bukkit.getPluginManager().getPlugin("PlaceholderAPI");
        Method method = null;
        boolean ready = false;
        if (plugin != null && plugin.isEnabled()) {
            try {
                Class<?> api = Class.forName(
                        "me.clip.placeholderapi.PlaceholderAPI",
                        true,
                        plugin.getClass().getClassLoader()
                );
                try {
                    method = api.getMethod("setPlaceholders", OfflinePlayer.class, String.class);
                } catch (NoSuchMethodException ignored) {
                    method = api.getMethod("setPlaceholders", Player.class, String.class);
                }
                ready = true;
            } catch (ReflectiveOperationException exception) {
                logger.log(Level.WARNING, "เชื่อม PlaceholderAPI ไม่สำเร็จ", exception);
            }
        }
        this.enabled = ready;
        this.setPlaceholders = method;
    }

    public boolean enabled() {
        return enabled;
    }

    public String apply(Player player, String text) {
        if (!enabled || text == null || !text.contains("%")) {
            return text;
        }
        try {
            Object resolved = setPlaceholders.invoke(null, player, text);
            return resolved instanceof String value ? value : text;
        } catch (ReflectiveOperationException exception) {
            logger.log(Level.WARNING, "แทนที่ตัวแปรไม่สำเร็จ", exception);
            return text;
        }
    }
}
