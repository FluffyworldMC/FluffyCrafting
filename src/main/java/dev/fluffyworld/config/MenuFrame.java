package dev.fluffyworld.config;

import dev.fluffyworld.item.ItemBuilder;
import dev.fluffyworld.util.Slots;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class MenuFrame {

    private final ConfigurationSection source;
    private final int size;
    private final String title;
    private final List<Integer> fillSlots;
    private final ItemStack fillItem;
    private final int backSlot;
    private final ItemStack backItem;
    private final List<String> backActions;
    private final List<Integer> previewSlots;
    private final ItemStack previewItem;
    private final List<Integer> categorySlots;
    private final int resultSlot;
    private final List<Integer> nextSlots;
    private final ItemStack nextItem;
    private final List<Integer> previousSlots;
    private final ItemStack previousItem;
    private final List<Integer> confirmSlots;
    private final ItemStack confirmItem;
    private final List<Integer> ingredientSlots;
    private final ItemStack ingredientItem;
    private final int categorySlot;
    private final ItemStack categoryItem;

    private MenuFrame(
            ConfigurationSection source,
            int size,
            String title,
            List<Integer> fillSlots,
            ItemStack fillItem,
            int backSlot,
            ItemStack backItem,
            List<String> backActions,
            List<Integer> previewSlots,
            ItemStack previewItem,
            List<Integer> categorySlots,
            int resultSlot,
            List<Integer> nextSlots,
            ItemStack nextItem,
            List<Integer> previousSlots,
            ItemStack previousItem,
            List<Integer> confirmSlots,
            ItemStack confirmItem,
            List<Integer> ingredientSlots,
            ItemStack ingredientItem,
            int categorySlot,
            ItemStack categoryItem
    ) {
        this.source = source;
        this.size = size;
        this.title = title;
        this.fillSlots = fillSlots;
        this.fillItem = fillItem;
        this.backSlot = backSlot;
        this.backItem = backItem;
        this.backActions = backActions;
        this.previewSlots = previewSlots;
        this.previewItem = previewItem;
        this.categorySlots = categorySlots;
        this.resultSlot = resultSlot;
        this.nextSlots = nextSlots;
        this.nextItem = nextItem;
        this.previousSlots = previousSlots;
        this.previousItem = previousItem;
        this.confirmSlots = confirmSlots;
        this.confirmItem = confirmItem;
        this.ingredientSlots = ingredientSlots;
        this.ingredientItem = ingredientItem;
        this.categorySlot = categorySlot;
        this.categoryItem = categoryItem;
    }

    public static MenuFrame parse(ConfigurationSection section) {
        int size = Slots.inventorySize(section.getInt("rows", 6));
        String title = section.getString("title", "Crafting");
        List<Integer> fillSlots = List.of();
        ItemStack fillItem = null;
        ConfigurationSection fill = section.getConfigurationSection("fill");
        if (fill != null) {
            fillSlots = readSlots(fill, size);
            fillItem = ItemBuilder.build(fill.getConfigurationSection("item"), fill);
        }
        int backSlot = -1;
        ItemStack backItem = null;
        List<String> backActions = List.of();
        ConfigurationSection back = section.getConfigurationSection("back");
        if (back != null) {
            List<Integer> slots = readSlots(back, size);
            backSlot = slots.isEmpty() ? -1 : slots.get(0);
            backItem = ItemBuilder.build(back.getConfigurationSection("item"), back);
            backActions = List.copyOf(back.getStringList("click_actions"));
        }
        Button preview = button(section, "preview_crafting", size);
        Button categories = button(section, "categories", size);
        Button results = button(section, "results", size);
        Button next = button(section, "next_crafting", size);
        Button previous = button(section, "prev_crafting", size);
        Button confirm = button(section, "confirm_crafting", size);
        Button ingredient = button(section, "ingredient_crafting", size);
        Button category = button(section, "category", size);
        int resultSlot = results.slots.isEmpty() ? -1 : results.slots.get(0);
        int categorySlot = category.slots.isEmpty() ? -1 : category.slots.get(0);
        return new MenuFrame(
                section,
                size,
                title,
                fillSlots,
                fillItem,
                backSlot,
                backItem,
                backActions,
                preview.slots,
                preview.item,
                categories.slots,
                resultSlot,
                next.slots,
                next.item,
                previous.slots,
                previous.item,
                confirm.slots,
                confirm.item,
                ingredient.slots,
                ingredient.item,
                categorySlot,
                category.item
        );
    }

    public MenuFrame overlay(ConfigurationSection overrides) {
        if (overrides == null || overrides.getKeys(false).isEmpty()) {
            return this;
        }
        YamlConfiguration merged = new YamlConfiguration();
        YamlFiles.copyInto(merged, source);
        for (String key : overrides.getKeys(false)) {
            if (key.equalsIgnoreCase("rows")) {
                continue;
            }
            ConfigurationSection section = overrides.getConfigurationSection(key);
            if (section == null) {
                merged.set(key, overrides.get(key));
                continue;
            }
            if (section.contains("slot") && !section.contains("slots")) {
                merged.set(key + ".slots", null);
            }
            YamlFiles.copyInto(merged, key, section);
        }
        return parse(merged);
    }

    public int size() {
        return size;
    }

    public String title() {
        return title;
    }

    public List<Integer> fillSlots() {
        return fillSlots;
    }

    public ItemStack fillItem() {
        return clone(fillItem);
    }

    public int backSlot() {
        return backSlot;
    }

    public ItemStack backItem() {
        return clone(backItem);
    }

    public List<String> backActions() {
        return backActions;
    }

    public List<Integer> previewSlots() {
        return previewSlots;
    }

    public ItemStack previewItem() {
        return clone(previewItem);
    }

    public List<Integer> categorySlots() {
        return categorySlots;
    }

    public int resultSlot() {
        return resultSlot;
    }

    public List<Integer> nextSlots() {
        return nextSlots;
    }

    public ItemStack nextItem() {
        return clone(nextItem);
    }

    public List<Integer> previousSlots() {
        return previousSlots;
    }

    public ItemStack previousItem() {
        return clone(previousItem);
    }

    public List<Integer> confirmSlots() {
        return confirmSlots;
    }

    public ItemStack confirmItem() {
        return clone(confirmItem);
    }

    public List<Integer> ingredientSlots() {
        return ingredientSlots;
    }

    public ItemStack ingredientItem() {
        return clone(ingredientItem);
    }

    public int categorySlot() {
        return categorySlot;
    }

    public ItemStack categoryItem() {
        return clone(categoryItem);
    }

    private static ItemStack clone(ItemStack stack) {
        return stack == null ? null : stack.clone();
    }

    private static Button button(ConfigurationSection parent, String key, int size) {
        return readButton(parent.getConfigurationSection(key), size);
    }

    static Button readButton(ConfigurationSection section, int size) {
        if (section == null) {
            return new Button(List.of(), null);
        }
        ItemStack item = section.getConfigurationSection("item") == null
                ? null
                : ItemBuilder.build(section.getConfigurationSection("item"), section);
        return new Button(readSlots(section, size), item);
    }

    private static List<Integer> readSlots(ConfigurationSection section, int size) {
        if (section.isString("slots") || section.isList("slots")) {
            return Slots.parse(section.getString("slots"), size);
        }
        if (section.isInt("slots")) {
            int slot = section.getInt("slots");
            return slot >= 0 && slot < size ? List.of(slot) : List.of();
        }
        if (section.contains("slot")) {
            int slot = section.getInt("slot");
            return slot >= 0 && slot < size ? List.of(slot) : List.of();
        }
        return List.of();
    }

    public record Button(List<Integer> slots, ItemStack item) {
    }
}
