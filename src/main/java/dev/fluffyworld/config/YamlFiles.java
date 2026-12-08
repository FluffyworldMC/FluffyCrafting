package dev.fluffyworld.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class YamlFiles {

    private YamlFiles() {
    }

    public static void copyInto(ConfigurationSection target, ConfigurationSection source) {
        for (String key : source.getKeys(false)) {
            ConfigurationSection child = source.getConfigurationSection(key);
            if (child != null) {
                copyInto(target, key, child);
            } else {
                target.set(key, source.get(key));
            }
        }
    }

    public static void copyInto(ConfigurationSection target, String key, ConfigurationSection source) {
        ConfigurationSection child = target.getConfigurationSection(key);
        if (child == null) {
            child = target.createSection(key);
        }
        copyInto(child, source);
    }

    public static YamlConfiguration read(File file) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (InvalidConfigurationException exception) {
            throw new IOException("อ่านไฟล์ " + file.getName() + " ไม่สำเร็จ", exception);
        }
        return yaml;
    }

    public static void replace(File file, YamlConfiguration yaml) throws IOException {
        Path target = file.toPath().toAbsolutePath();
        Path temporary = Files.createTempFile(target.getParent(), "config-", ".tmp");
        try {
            yaml.save(temporary.toFile());
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
