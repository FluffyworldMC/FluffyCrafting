package dev.fluffyworld.craft;

import dev.fluffyworld.config.YamlFiles;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class CraftRecipe {

    private static final List<String> MENU_KEYS = List.of(
            "title",
            "fill",
            "back",
            "preview_crafting",
            "categories",
            "results",
            "next_crafting",
            "prev_crafting",
            "confirm_crafting",
            "ingredient_crafting"
    );

    private final String id;
    private final File file;
    private final String result;
    private final List<String> conditions;
    private final int priority;
    private final String category;
    private final List<String> actions;
    private final List<String> requires;
    private final RecipeSettings settings;
    private final ConfigurationSection menuOverrides;

    private CraftRecipe(
            String id,
            File file,
            String result,
            List<String> conditions,
            int priority,
            String category,
            List<String> actions,
            List<String> requires,
            RecipeSettings settings,
            ConfigurationSection menuOverrides
    ) {
        this.id = id;
        this.file = file;
        this.result = result;
        this.conditions = conditions;
        this.priority = priority;
        this.category = category;
        this.actions = actions;
        this.requires = requires;
        this.settings = settings;
        this.menuOverrides = menuOverrides;
    }

    static CraftRecipe load(File file, YamlConfiguration yaml) {
        String name = file.getName();
        String id = name.endsWith(".yml") ? name.substring(0, name.length() - 4) : name;
        RecipeSettings settings = yaml.isConfigurationSection("settings")
                ? RecipeSettings.read(yaml.getConfigurationSection("settings"))
                : RecipeSettings.read(yaml.getStringList("settings"));
        return new CraftRecipe(
                id,
                file,
                yaml.getString("item_recipe", ""),
                List.copyOf(yaml.getStringList("conditions")),
                yaml.getInt("priority", 0),
                yaml.getString("category", ""),
                List.copyOf(yaml.getStringList("actions_when_crafted")),
                List.copyOf(yaml.getStringList("requires")),
                settings,
                readMenuOverrides(yaml)
        );
    }

    private static ConfigurationSection readMenuOverrides(YamlConfiguration yaml) {
        YamlConfiguration overrides = new YamlConfiguration();
        for (String key : MENU_KEYS) {
            ConfigurationSection section = yaml.getConfigurationSection(key);
            if (section != null) {
                YamlFiles.copyInto(overrides, key, section);
            } else if (yaml.contains(key)) {
                overrides.set(key, yaml.get(key));
            }
        }
        ConfigurationSection menu = yaml.getConfigurationSection("menu");
        if (menu != null) {
            for (String key : menu.getKeys(false)) {
                if (key.equalsIgnoreCase("rows")) {
                    continue;
                }
                ConfigurationSection section = menu.getConfigurationSection(key);
                if (section != null) {
                    YamlFiles.copyInto(overrides, key, section);
                } else {
                    overrides.set(key, menu.get(key));
                }
            }
        }
        return overrides.getKeys(false).isEmpty() ? null : overrides;
    }

    public String id() {
        return id;
    }

    public File file() {
        return file;
    }

    public String result() {
        return result;
    }

    public List<String> conditions() {
        return conditions;
    }

    public int priority() {
        return priority;
    }

    public String category() {
        return category;
    }

    public List<String> actions() {
        return actions;
    }

    public List<String> requires() {
        return requires;
    }

    public RecipeSettings settings() {
        return settings;
    }

    public ConfigurationSection menuOverrides() {
        return menuOverrides;
    }

    public boolean hideFlags() {
        return settings.hideFlags();
    }

    public boolean ignoreCustomModelData() {
        return settings.ignoreCustomModelData();
    }

    public boolean ignoreEnchants() {
        return settings.ignoreEnchants();
    }

    public boolean ignoreName() {
        return settings.ignoreName();
    }

    public boolean ignoreLore() {
        return settings.ignoreLore();
    }

    public boolean oneTime() {
        return settings.oneTime();
    }

    public boolean noItem() {
        return settings.noItem();
    }

    public boolean soulbound() {
        return settings.soulbound();
    }

    public static List<String> cleanList(List<String> lines) {
        List<String> cleaned = new ArrayList<>();
        for (String line : lines) {
            if (line != null && !line.isBlank()) {
                cleaned.add(line);
            }
        }
        return cleaned;
    }
}
