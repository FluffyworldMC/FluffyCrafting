package dev.fluffyworld.sound;

import dev.fluffyworld.FluffyCrafting;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class CraftSounds {

    private final FluffyCrafting plugin;
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    public CraftSounds(FluffyCrafting plugin) {
        this.plugin = plugin;
    }

    public void play(Player player, String id) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("sounds." + id);
        if (section == null) {
            return;
        }
        String raw = section.getString("sound", "");
        if (raw == null || raw.isBlank()) {
            return;
        }
        String namespaced = raw.contains(":") ? raw.trim() : "minecraft:" + raw.trim();
        float volume = (float) section.getDouble("volume", 1.0);
        float pitch = (float) section.getDouble("pitch", 1.0);
        try {
            player.playSound(Sound.sound(Key.key(namespaced), Sound.Source.MASTER, volume, pitch));
        } catch (RuntimeException exception) {
            if (warned.add(namespaced)) {
                plugin.getLogger().log(Level.WARNING, "เล่นเสียง " + namespaced + " ไม่ได้", exception);
            }
        }
    }
}
