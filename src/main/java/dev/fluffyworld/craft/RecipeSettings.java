package dev.fluffyworld.craft;

import org.bukkit.configuration.ConfigurationSection;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RecipeSettings {

    public static final String HIDE_FLAGS = "hide_required_items_flags";
    public static final String IGNORE_CMD = "ignore_required_items_custom_model_data";
    public static final String IGNORE_ENCHANTS = "ignore_required_items_enchants";
    public static final String IGNORE_NAME = "ignore_required_items_name";
    public static final String IGNORE_LORE = "ignore_required_items_lore";
    public static final String ONE_TIME = "one_time_crafting";
    public static final String NO_ITEM = "no_item";
    public static final String SOULBOUND = "soulbound";

    public static final List<String> KEYS = List.of(
            HIDE_FLAGS,
            IGNORE_CMD,
            IGNORE_ENCHANTS,
            IGNORE_NAME,
            IGNORE_LORE,
            ONE_TIME,
            NO_ITEM,
            SOULBOUND
    );

    private boolean hideFlags = true;
    private boolean ignoreCustomModelData = true;
    private boolean ignoreEnchants = true;
    private boolean ignoreName = true;
    private boolean ignoreLore = true;
    private boolean oneTime;
    private boolean noItem;
    private boolean soulbound;

    public static RecipeSettings defaults() {
        return new RecipeSettings();
    }

    public static RecipeSettings copy(RecipeSettings source) {
        RecipeSettings copy = new RecipeSettings();
        if (source == null) {
            return copy;
        }
        copy.hideFlags = source.hideFlags;
        copy.ignoreCustomModelData = source.ignoreCustomModelData;
        copy.ignoreEnchants = source.ignoreEnchants;
        copy.ignoreName = source.ignoreName;
        copy.ignoreLore = source.ignoreLore;
        copy.oneTime = source.oneTime;
        copy.noItem = source.noItem;
        copy.soulbound = source.soulbound;
        return copy;
    }

    public static RecipeSettings read(ConfigurationSection section) {
        RecipeSettings settings = defaults();
        if (section == null) {
            return settings;
        }
        for (String key : KEYS) {
            if (section.contains(key)) {
                settings.apply(key, section.getBoolean(key));
            }
        }
        return settings;
    }

    public static RecipeSettings read(List<String> lines) {
        RecipeSettings settings = defaults();
        for (String line : lines) {
            if (line == null) {
                continue;
            }
            int colon = line.indexOf(':');
            if (colon < 0) {
                continue;
            }
            String key = clean(line.substring(0, colon));
            boolean value = Boolean.parseBoolean(clean(line.substring(colon + 1)));
            settings.apply(key, value);
        }
        return settings;
    }

    public boolean enabled(String key) {
        return switch (key) {
            case HIDE_FLAGS -> hideFlags;
            case IGNORE_CMD -> ignoreCustomModelData;
            case IGNORE_ENCHANTS -> ignoreEnchants;
            case IGNORE_NAME -> ignoreName;
            case IGNORE_LORE -> ignoreLore;
            case ONE_TIME -> oneTime;
            case NO_ITEM -> noItem;
            case SOULBOUND -> soulbound;
            default -> false;
        };
    }

    public void toggle(String key) {
        apply(key, !enabled(key));
    }

    public boolean hideFlags() {
        return hideFlags;
    }

    public boolean ignoreCustomModelData() {
        return ignoreCustomModelData;
    }

    public boolean ignoreEnchants() {
        return ignoreEnchants;
    }

    public boolean ignoreName() {
        return ignoreName;
    }

    public boolean ignoreLore() {
        return ignoreLore;
    }

    public boolean oneTime() {
        return oneTime;
    }

    public boolean noItem() {
        return noItem;
    }

    public boolean soulbound() {
        return soulbound;
    }

    void write(ConfigurationSection section) {
        for (String key : KEYS) {
            section.set(key, enabled(key));
        }
    }

    void writeChanges(ConfigurationSection yaml, RecipeSettings original) {
        for (String key : KEYS) {
            if (enabled(key) != original.enabled(key)) {
                yaml.set("settings." + key, enabled(key));
            }
        }
    }

    static boolean migrateLegacy(ConfigurationSection yaml) throws IOException {
        List<?> legacy = yaml.getList("settings");
        if (legacy == null) {
            return false;
        }
        Map<String, Object> settings = new LinkedHashMap<>();
        for (Object entry : legacy) {
            if (entry instanceof Map<?, ?> mapping) {
                for (var pair : mapping.entrySet()) {
                    if (!(pair.getKey() instanceof String key) || key.isBlank() || pair.getValue() == null) {
                        throw new IOException("พบคีย์หรือค่าใน settings ที่แปลงไม่ได้");
                    }
                    settings.put(key, pair.getValue());
                }
                continue;
            }
            if (!(entry instanceof String line) || line.indexOf(':') <= 0) {
                throw new IOException("พบรายการใน settings ที่แปลงไม่ได้");
            }
            int colon = line.indexOf(':');
            String key = clean(line.substring(0, colon));
            if (key.isEmpty()) {
                throw new IOException("พบคีย์ว่างใน settings");
            }
            String text = line.substring(colon + 1).trim();
            String value = clean(text);
            settings.put(key, KEYS.contains(key) || "true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)
                    ? Boolean.parseBoolean(value) : text);
        }
        var options = yaml.getRoot().options();
        char separator = options.pathSeparator();
        try {
            options.pathSeparator('\0');
            yaml.createSection("settings", settings);
        } finally {
            options.pathSeparator(separator);
        }
        return true;
    }

    private void apply(String key, boolean value) {
        switch (key) {
            case HIDE_FLAGS -> hideFlags = value;
            case IGNORE_CMD -> ignoreCustomModelData = value;
            case IGNORE_ENCHANTS -> ignoreEnchants = value;
            case IGNORE_NAME -> ignoreName = value;
            case IGNORE_LORE -> ignoreLore = value;
            case ONE_TIME -> oneTime = value;
            case NO_ITEM -> noItem = value;
            case SOULBOUND -> soulbound = value;
            default -> {
            }
        }
    }

    private static String clean(String text) {
        return text.trim().replace("'", "").replace("\"", "");
    }
}
