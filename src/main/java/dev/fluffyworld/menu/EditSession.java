package dev.fluffyworld.menu;

import dev.fluffyworld.craft.RecipeSettings;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

public final class EditSession {

    private final String recipeId;
    private String categoryId;
    private final RecipeSettings settings;
    private final Map<Integer, ItemStack> items;

    private EditSession(String recipeId, String categoryId, RecipeSettings settings, Map<Integer, ItemStack> items) {
        this.recipeId = recipeId;
        this.categoryId = categoryId;
        this.settings = settings;
        this.items = items;
    }

    public static EditSession capture(MenuHolder holder, Inventory inventory) {
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        for (int slot : holder.editSlots()) {
            ItemStack stack = inventory.getItem(slot);
            items.put(slot, stack == null || stack.getType().isAir() ? null : stack.clone());
        }
        return new EditSession(holder.recipeId(), holder.categoryId(), RecipeSettings.copy(holder.settings()), items);
    }

    public String recipeId() {
        return recipeId;
    }

    public String categoryId() {
        return categoryId;
    }

    public void categoryId(String categoryId) {
        this.categoryId = categoryId == null ? "" : categoryId;
    }

    public RecipeSettings settings() {
        return settings;
    }

    public Map<Integer, ItemStack> items() {
        return items;
    }
}
