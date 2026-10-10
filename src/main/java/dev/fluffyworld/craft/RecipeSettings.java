package dev.fluffyworld.craft;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;

public final class RecipeSettings {

    public static final String HIDE_FLAGS = "hide_required_items_flags";
    public static final String IGNORE_CMD = "ignore_required_items_custom_model_data";
    public static final String IGNORE_ENCHANTS = "ignore_required_items_enchants";
    public static final String IGNORE_NAME = "ignore_required_items_name";
    public static final String IGNORE_LORE = "ignore_required_items_lore";
    public static final String ONE_TIME = "one_time_crafting";
    public static final String NO_ITEM = "no_item";

    public static final List<String> KEYS = List.of(
            HIDE_FLAGS,
            IGNORE_CMD,
            IGNORE_ENCHANTS,
            IGNORE_NAME,
            IGNORE_LORE,
            ONE_TIME,
            NO_ITEM
    );

    private boolean hideFlags = true;
    private boolean ignoreCustomModelData = true;
    private boolean ignoreEnchants = true;
    private boolean ignoreName = true;
    private boolean ignoreLore = true;
    private boolean oneTime;
    private boolean noItem;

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

    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        for (String key : KEYS) {
            lines.add(key + ": " + enabled(key));
        }
        return lines;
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
            default -> {
            }
        }
    }

    private static String clean(String text) {
        return text.trim().replace("'", "").replace("\"", "");
    }
}
