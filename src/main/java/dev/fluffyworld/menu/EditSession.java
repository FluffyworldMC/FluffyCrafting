package dev.fluffyworld.menu;

import dev.fluffyworld.craft.CraftRecipe;
import dev.fluffyworld.craft.RecipeSettings;
import dev.fluffyworld.craft.RecipeStore;

import java.util.List;

final class EditSession {

    final CraftRecipe original;
    final RecipeSettings settings;
    String category;
    Integer priority;
    String result;
    List<String> requires;
    List<String> conditions;
    List<String> actions;

    EditSession(CraftRecipe recipe) {
        original = recipe;
        settings = RecipeSettings.copy(recipe.settings());
        category = recipe.category();
        result = recipe.result();
        requires = recipe.requires();
        conditions = recipe.conditions();
        actions = recipe.actions();
    }

    String priorityText() {
        if (priority != null) {
            return priority.toString();
        }
        return category.equalsIgnoreCase(original.category()) ? Integer.toString(original.priority()) : "";
    }

    RecipeStore.Update snapshot(String result, List<String> requires) {
        return new RecipeStore.Update(result, requires, category, priority, conditions, actions, RecipeSettings.copy(settings));
    }
}
