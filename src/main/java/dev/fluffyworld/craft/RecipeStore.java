package dev.fluffyworld.craft;

import dev.fluffyworld.FluffyCrafting;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public final class RecipeStore {

    private final FluffyCrafting plugin;
    private final Object lock = new Object();
    private volatile Map<String, CraftRecipe> recipes = Map.of();

    public RecipeStore(FluffyCrafting plugin) {
        this.plugin = plugin;
    }

    public void load() {
        synchronized (lock) {
            loadLocked();
        }
    }

    public CraftRecipe get(String id) {
        if (id == null) {
            return null;
        }
        CraftRecipe direct = recipes.get(id);
        if (direct != null) {
            return direct;
        }
        for (CraftRecipe recipe : recipes.values()) {
            if (recipe.id().equalsIgnoreCase(id)) {
                return recipe;
            }
        }
        return null;
    }

    public List<String> ids() {
        return List.copyOf(recipes.keySet());
    }

    public List<CraftRecipe> inCategory(String category) {
        List<CraftRecipe> found = new ArrayList<>();
        for (CraftRecipe recipe : recipes.values()) {
            if (recipe.category() != null && recipe.category().equalsIgnoreCase(category)) {
                found.add(recipe);
            }
        }
        found.sort(Comparator.comparingInt(CraftRecipe::priority).thenComparing(CraftRecipe::id));
        return found;
    }

    public boolean create(String name, String category, String itemRecipe) throws IOException {
        synchronized (lock) {
            File folder = new File(plugin.getDataFolder(), "craftings");
            if (!folder.exists() && !folder.mkdirs()) {
                throw new IOException("สร้างโฟลเดอร์สูตรไม่สำเร็จ");
            }
            File file = new File(folder, name + ".yml");
            if (file.exists()) {
                return false;
            }
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.set("item_recipe", itemRecipe);
            yaml.set("conditions", List.of());
            yaml.set("priority", 1);
            yaml.set("category", category);
            yaml.set("actions_when_crafted", List.of());
            yaml.set("requires", List.of());
            yaml.set("settings", RecipeSettings.defaults().lines());
            yaml.save(file);
            loadLocked();
            return true;
        }
    }

    public boolean delete(String name) {
        synchronized (lock) {
            CraftRecipe recipe = get(name);
            if (recipe == null) {
                return false;
            }
            File file = recipe.file();
            if (file.exists() && !file.delete()) {
                plugin.getLogger().warning("ลบสูตร " + file.getName() + " ไม่สำเร็จ");
                return false;
            }
            loadLocked();
            return true;
        }
    }

    public void updateItems(File file, String itemRecipe, List<String> requires, String category, List<String> settings) throws IOException {
        synchronized (lock) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            yaml.set("item_recipe", itemRecipe);
            yaml.set("requires", requires);
            String nextCategory = category == null ? "" : category;
            String previous = yaml.getString("category", "");
            int priority = yaml.getInt("priority", 1);
            if (nextCategory.isBlank()) {
                priority = 1;
            } else if (previous == null || !nextCategory.equalsIgnoreCase(previous)) {
                priority = nextPriority(nextCategory, file);
            }
            yaml.set("category", nextCategory);
            yaml.set("priority", priority);
            yaml.set("settings", settings);
            yaml.save(file);
            loadLocked();
        }
    }

    private int nextPriority(String category, File self) {
        int highest = 0;
        String selfPath = self.getAbsolutePath();
        for (CraftRecipe recipe : recipes.values()) {
            if (recipe.file().getAbsolutePath().equals(selfPath)) {
                continue;
            }
            if (recipe.category() != null && recipe.category().equalsIgnoreCase(category)) {
                highest = Math.max(highest, recipe.priority());
            }
        }
        return highest + 1;
    }

    private void loadLocked() {
        File folder = new File(plugin.getDataFolder(), "craftings");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("สร้างโฟลเดอร์สูตรไม่สำเร็จ");
        }
        Map<String, CraftRecipe> loaded = new LinkedHashMap<>();
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            Arrays.sort(files, Comparator.comparing(File::getName));
            for (File file : files) {
                try {
                    CraftRecipe recipe = CraftRecipe.load(file);
                    if (recipe.result() == null || recipe.result().isBlank()) {
                        plugin.getLogger().warning("สูตร " + file.getName() + " ไม่มี item_recipe");
                        continue;
                    }
                    loaded.put(recipe.id(), recipe);
                } catch (RuntimeException exception) {
                    plugin.getLogger().log(Level.WARNING, "โหลดสูตร " + file.getName() + " ไม่ได้", exception);
                }
            }
        }
        recipes = Map.copyOf(loaded);
    }
}
