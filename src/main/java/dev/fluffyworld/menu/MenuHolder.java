package dev.fluffyworld.menu;

import dev.fluffyworld.craft.RecipeSettings;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MenuHolder implements InventoryHolder {

    public enum Kind {
        MAIN,
        CATEGORY,
        CRAFT,
        EDIT,
        PICK
    }

    private Inventory inventory;
    private final Kind kind;
    private String categoryId = "";
    private int recipeIndex;
    private String recipeId = "";
    private final Map<Integer, String> categorySlots = new LinkedHashMap<>();
    private final Map<Integer, String> recipeSlots = new LinkedHashMap<>();
    private final Set<Integer> editSlots = new LinkedHashSet<>();
    private final List<Integer> ingredientSlots = new ArrayList<>();
    private final Set<Integer> confirmSlots = new LinkedHashSet<>();
    private final Set<Integer> nextSlots = new LinkedHashSet<>();
    private final Set<Integer> previousSlots = new LinkedHashSet<>();
    private final Map<Integer, String> settingSlots = new LinkedHashMap<>();
    private RecipeSettings settings = RecipeSettings.defaults();
    private int resultSlot = -1;
    private int backSlot = -1;
    private int categorySlot = -1;
    private List<String> backActions = List.of();
    private EditSession session;
    private ItemStack ingredientPlaceholder;
    private boolean returned;

    public MenuHolder(Kind kind) {
        this.kind = kind;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        if (inventory == null) {
            throw new IllegalStateException("เมนูยังไม่ถูกสร้าง");
        }
        return inventory;
    }

    public Kind kind() {
        return kind;
    }

    public String categoryId() {
        return categoryId;
    }

    public void categoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public int recipeIndex() {
        return recipeIndex;
    }

    public void recipeIndex(int recipeIndex) {
        this.recipeIndex = recipeIndex;
    }

    public String recipeId() {
        return recipeId;
    }

    public void recipeId(String recipeId) {
        this.recipeId = recipeId;
    }

    public Map<Integer, String> categorySlots() {
        return categorySlots;
    }

    public Map<Integer, String> recipeSlots() {
        return recipeSlots;
    }

    public Set<Integer> editSlots() {
        return editSlots;
    }

    public List<Integer> ingredientSlots() {
        return ingredientSlots;
    }

    public Set<Integer> confirmSlots() {
        return confirmSlots;
    }

    public Set<Integer> nextSlots() {
        return nextSlots;
    }

    public Set<Integer> previousSlots() {
        return previousSlots;
    }

    public Map<Integer, String> settingSlots() {
        return settingSlots;
    }

    public RecipeSettings settings() {
        return settings;
    }

    public void settings(RecipeSettings settings) {
        this.settings = settings == null ? RecipeSettings.defaults() : settings;
    }

    public int resultSlot() {
        return resultSlot;
    }

    public void resultSlot(int resultSlot) {
        this.resultSlot = resultSlot;
    }

    public int backSlot() {
        return backSlot;
    }

    public void backSlot(int backSlot) {
        this.backSlot = backSlot;
    }

    public int categorySlot() {
        return categorySlot;
    }

    public void categorySlot(int categorySlot) {
        this.categorySlot = categorySlot;
    }

    public List<String> backActions() {
        return backActions;
    }

    public void backActions(List<String> backActions) {
        this.backActions = backActions;
    }

    public EditSession session() {
        return session;
    }

    public void session(EditSession session) {
        this.session = session;
    }

    public ItemStack ingredientPlaceholder() {
        return ingredientPlaceholder == null ? null : ingredientPlaceholder.clone();
    }

    public void ingredientPlaceholder(ItemStack ingredientPlaceholder) {
        this.ingredientPlaceholder = ingredientPlaceholder == null ? null : ingredientPlaceholder.clone();
    }

    public void clearButtons() {
        categorySlots.clear();
        recipeSlots.clear();
        editSlots.clear();
        ingredientSlots.clear();
        confirmSlots.clear();
        nextSlots.clear();
        previousSlots.clear();
        settingSlots.clear();
        resultSlot = -1;
        backSlot = -1;
        categorySlot = -1;
        backActions = List.of();
    }

    public boolean markReturned() {
        if (returned) {
            return false;
        }
        returned = true;
        return true;
    }
}
