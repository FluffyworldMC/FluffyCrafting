package dev.fluffyworld.config;

import dev.fluffyworld.FluffyCrafting;
import dev.fluffyworld.craft.CraftRecipe;
import dev.fluffyworld.craft.RecipeStore;
import dev.fluffyworld.item.ItemBuilder;
import dev.fluffyworld.util.Text;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PluginFiles {

    private final Messages messages;
    private final MenuFrame mainMenu;
    private final List<CategoryIcon> categories;
    private final Map<String, MenuFrame> categoryMenus;
    private final Map<String, MenuFrame> craftMenus;
    private final MenuFrame categoryFallback;
    private final MenuFrame craftFallback;
    private final ConfigurationSection craftingConfig;

    private PluginFiles(
            Messages messages,
            MenuFrame mainMenu,
            List<CategoryIcon> categories,
            Map<String, MenuFrame> categoryMenus,
            Map<String, MenuFrame> craftMenus,
            MenuFrame categoryFallback,
            MenuFrame craftFallback,
            ConfigurationSection craftingConfig
    ) {
        this.messages = messages;
        this.mainMenu = mainMenu;
        this.categories = categories;
        this.categoryMenus = categoryMenus;
        this.craftMenus = craftMenus;
        this.categoryFallback = categoryFallback;
        this.craftFallback = craftFallback;
        this.craftingConfig = craftingConfig;
    }

    public static PluginFiles load(FluffyCrafting plugin) {
        ensure(plugin, "categories.yml");
        ensure(plugin, "messages.yml");
        ensure(plugin, "menu/main.yml");
        ensure(plugin, "menu/catergory.yml");
        ensure(plugin, "menu/crafting.yml");

        File folder = plugin.getDataFolder();
        File craftings = new File(folder, "craftings");
        try {
            if (RecipeStore.isEmpty(craftings)) {
                ensure(plugin, "craftings/example_craft.yml");
            }
        } catch (IOException exception) {
            plugin.getLogger().warning("ตรวจโฟลเดอร์สูตรไม่สำเร็จ: " + exception.getMessage());
        }

        Messages messages = Messages.load(new File(folder, "messages.yml"), plugin.getLogger());
        MenuFrame mainMenu = MenuFrame.parse(YamlConfiguration.loadConfiguration(new File(folder, "menu/main.yml")));
        List<CategoryIcon> categories = readCategories(YamlConfiguration.loadConfiguration(new File(folder, "categories.yml")));
        LoadedMenus categoryMenus = readMenus(new File(folder, "menu/catergory.yml"));
        LoadedMenus craftMenus = readMenus(new File(folder, "menu/crafting.yml"));
        return new PluginFiles(
                messages,
                mainMenu,
                categories,
                categoryMenus.menus(),
                craftMenus.menus(),
                categoryMenus.fallback(),
                craftMenus.fallback(),
                craftMenus.source()
        );
    }

    public Messages messages() {
        return messages;
    }

    public MenuFrame mainMenu() {
        return mainMenu;
    }

    public List<CategoryIcon> categories() {
        return categories;
    }

    public PluginFiles createCategory(File file, String id, Map<String, Object> item) throws IOException {
        YamlConfiguration yaml = file.exists() ? YamlFiles.read(file) : new YamlConfiguration();
        for (String existing : yaml.getKeys(false)) {
            if (existing.equalsIgnoreCase(id)) {
                return null;
            }
        }
        yaml.createSection(id + ".item", item);
        List<CategoryIcon> updated = readCategories(yaml);
        YamlFiles.replace(file, yaml);
        return new PluginFiles(messages, mainMenu, updated, categoryMenus, craftMenus, categoryFallback, craftFallback, craftingConfig);
    }

    public MenuFrame categoryMenu(String id) {
        MenuFrame found = find(categoryMenus, id);
        return found != null ? found : categoryFallback;
    }

    public MenuFrame craftMenu(String id) {
        MenuFrame found = find(craftMenus, id);
        return found != null ? found : craftFallback;
    }

    public MenuFrame.Button craftConfirm(MenuFrame frame, CraftRecipe recipe) {
        if (frame == null) return new MenuFrame.Button(List.of(), null);
        ConfigurationSection override = confirmOverride(craftingConfig, recipe.category(), recipe.id());
        MenuFrame.Button button = override == null ? new MenuFrame.Button(frame.confirmSlots(), frame.confirmItem())
                : MenuFrame.readButton(override, frame.size());
        return new MenuFrame.Button(button.slots(),
                Text.expandRecipeLore(button.item(), recipe.requires(), recipe.conditions()));
    }

    static ConfigurationSection confirmOverride(ConfigurationSection menus, String category, String recipe) {
        ConfigurationSection specific = confirmSection(menus, recipe);
        if (specific == null) return null;
        YamlConfiguration result = new YamlConfiguration();
        for (String id : new String[]{"default", category, recipe}) {
            ConfigurationSection section = confirmSection(menus, id);
            if (section == null) continue;
            if (section.contains("slot") && !section.contains("slots")) result.set("slots", null);
            copyInto(result, section);
        }
        return result;
    }

    private static ConfigurationSection confirmSection(ConfigurationSection menus, String id) {
        if (id == null || id.isBlank()) return null;
        for (String key : menus.getKeys(false)) {
            if (key.equalsIgnoreCase(id)) return menus.getConfigurationSection(key + ".confirm_crafting");
        }
        return null;
    }

    public String resolveCategory(String input) {
        if (input == null) {
            return null;
        }
        for (CategoryIcon icon : categories) {
            if (icon.id().equalsIgnoreCase(input)) {
                return icon.id();
            }
        }
        for (String id : categoryMenus.keySet()) {
            if (id.equalsIgnoreCase(input)) {
                return id;
            }
        }
        return null;
    }

    public String firstCategory() {
        if (!categories.isEmpty()) {
            return categories.get(0).id();
        }
        if (!categoryMenus.isEmpty()) {
            return categoryMenus.keySet().iterator().next();
        }
        return "example_craft";
    }

    private static MenuFrame find(Map<String, MenuFrame> menus, String id) {
        if (id == null) {
            return null;
        }
        MenuFrame direct = menus.get(id);
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, MenuFrame> entry : menus.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(id)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static List<CategoryIcon> readCategories(YamlConfiguration yaml) {
        List<CategoryIcon> icons = new ArrayList<>();
        for (String id : yaml.getKeys(false)) {
            ConfigurationSection section = yaml.getConfigurationSection(id);
            if (section == null) {
                continue;
            }
            Integer slot = section.contains("slot") ? section.getInt("slot") : null;
            ConfigurationSection item = section.getConfigurationSection("item");
            ItemStack icon = ItemBuilder.build(item, section);
            icons.add(new CategoryIcon(id, slot, icon));
        }
        return List.copyOf(icons);
    }

    private static LoadedMenus readMenus(File file) {
        Map<String, MenuFrame> menus = new LinkedHashMap<>();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection defaults = yaml.getConfigurationSection("default");
        MenuFrame fallback = defaults != null && defaults.contains("rows") ? MenuFrame.parse(defaults) : null;
        for (String id : yaml.getKeys(false)) {
            if (id.equalsIgnoreCase("default")) {
                continue;
            }
            ConfigurationSection section = yaml.getConfigurationSection(id);
            if (section == null) {
                continue;
            }
            ConfigurationSection merged = defaults == null ? section : merge(defaults, section);
            if (!merged.contains("rows")) {
                continue;
            }
            menus.put(id, MenuFrame.parse(merged));
        }
        return new LoadedMenus(fallback, Map.copyOf(menus), yaml);
    }

    private static ConfigurationSection merge(ConfigurationSection base, ConfigurationSection override) {
        YamlConfiguration merged = new YamlConfiguration();
        copyInto(merged, base);
        copyInto(merged, override);
        return merged;
    }

    private static void copyInto(ConfigurationSection target, ConfigurationSection source) {
        for (String key : source.getKeys(false)) {
            if (source.isConfigurationSection(key)) {
                ConfigurationSection child = target.getConfigurationSection(key);
                if (child == null) {
                    child = target.createSection(key);
                }
                copyInto(child, source.getConfigurationSection(key));
            } else {
                target.set(key, source.get(key));
            }
        }
    }

    private record LoadedMenus(MenuFrame fallback, Map<String, MenuFrame> menus, ConfigurationSection source) {
    }

    private static void ensure(FluffyCrafting plugin, String path) {
        File out = new File(plugin.getDataFolder(), path);
        if (out.exists()) {
            return;
        }
        File parent = out.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            plugin.getLogger().warning("สร้างโฟลเดอร์ไม่สำเร็จ: " + parent.getPath());
        }
        plugin.saveResource(path, false);
    }

    public record CategoryIcon(String id, Integer slot, ItemStack item) {
    }
}
