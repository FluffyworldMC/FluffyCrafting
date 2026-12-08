package dev.fluffyworld.menu;

import ai.resourcepack.dialogs.api.ClickContext;
import ai.resourcepack.dialogs.api.DialogContainer;
import ai.resourcepack.dialogs.api.DialogEngine;
import ai.resourcepack.dialogs.api.DialogEngineAPI;
import ai.resourcepack.dialogs.api.event.DialogCloseEvent;
import ai.resourcepack.dialogs.api.event.DialogOpenEvent;
import dev.fluffyworld.FluffyCrafting;
import dev.fluffyworld.config.MenuFrame;
import dev.fluffyworld.config.PluginFiles.CategoryIcon;
import dev.fluffyworld.craft.Actions;
import dev.fluffyworld.craft.Conditions;
import dev.fluffyworld.craft.CraftRecipe;
import dev.fluffyworld.item.ItemSpec;
import dev.fluffyworld.util.Tasks;
import dev.fluffyworld.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.StringJoiner;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

final class CraftStudioDialog implements Listener {

    private static final String ID = "menu2:craft";
    private static final int CARDS = 20;
    private static final int INGREDIENTS = 12;
    private static final int RESULT = CARDS + INGREDIENTS;
    private static final String CATEGORY = "fc_category";
    private static final String RECIPE = "fc_recipe";
    private static final String VIEW = "fc_view";
    private static final String INGREDIENT_PAGE = "fc_ingredient_page";

    private final FluffyCrafting plugin;
    private final Menus menus;
    private final DialogEngineAPI dialogs;
    private final Map<UUID, Preview> previews = new ConcurrentHashMap<>();

    CraftStudioDialog(FluffyCrafting plugin, Menus menus) {
        this.plugin = plugin;
        this.menus = menus;
        dialogs = DialogEngine.api();
        for (int i = 0; i < CARDS; i++) registerSlot("fc_entry_" + i, i);
        for (int i = 0; i < INGREDIENTS; i++) registerSlot("fluffycrafting_ing_" + i, CARDS + i);
        registerSlot("fluffycrafting_result", RESULT);
        dialogs.registerAction(plugin, "fluffycrafting:craft", this::click);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    boolean openMain(Player player) {
        return open(player, Page.MAIN, Map.of());
    }

    boolean openCategory(Player player, String id) {
        return open(player, Page.CATEGORY, Map.of(CATEGORY, id));
    }

    boolean openRecipe(Player player, CraftRecipe recipe) {
        return open(player, Page.CRAFTING, Map.of(CATEGORY, recipe.category(), RECIPE, recipe.id()));
    }

    private boolean open(Player player, Page page, Map<String, String> values) {
        if (!available(player) || !dialogs.hasPage(ID, Page.CATEGORY.id) || !dialogs.hasPage(ID, Page.CRAFTING.id)) {
            return false;
        }
        if (player.getOpenInventory().getTopInventory().getType() != InventoryType.CRAFTING) {
            player.closeInventory();
        }
        Map<String, String> opening = new java.util.HashMap<>(values);
        opening.put(VIEW, page.name());
        return page == Page.MAIN ? dialogs.open(player, ID, opening) : dialogs.openPage(player, ID, page.id, opening);
    }

    private boolean available(Player player) {
        return player.isOnline() && player.hasPermission("fluffycrafting.use") && dialogs.canOpen(player, ID);
    }

    @EventHandler(ignoreCancelled = true)
    public void onOpen(DialogOpenEvent event) {
        if (!ID.equals(event.getDialogId())) return;
        Player player = event.getPlayer();
        if (!available(player)) {
            event.setCancelled(true);
            return;
        }

        Map<String, String> values = event.values();
        Inventory[] shown = new Inventory[RESULT + 1];
        Page page = Page.from(event.getPageId(), values.get(VIEW));
        values.put(VIEW, page.name());
        CraftRecipe recipe = page == Page.CRAFTING ? selectedRecipe(values.get(CATEGORY), values.get(RECIPE)) : null;

        switch (page) {
            case MAIN -> showCategories(values, shown);
            case CATEGORY -> showRecipes(values, shown);
            case CRAFTING -> showRecipe(player, recipe, values, shown);
        }
        previews.put(player.getUniqueId(), new Preview(shown, recipe));
    }

    private void showCategories(Map<String, String> values, Inventory[] shown) {
        List<CategoryIcon> categories = plugin.files().categories();
        int offset = browseOffset(values, Page.MAIN, categories.size());
        for (int i = 0; i < CARDS; i++) {
            CategoryIcon category = offset + i < categories.size() ? categories.get(offset + i) : null;
            if (category == null) {
                showEntry(values, shown, i, null, null, "");
            } else {
                showEntry(values, shown, i, category.id(), category.item(), itemName(category.item(), category.id()));
            }
        }
    }

    private void showRecipes(Map<String, String> values, Inventory[] shown) {
        String id = values.getOrDefault(CATEGORY, "");
        List<CraftRecipe> recipes = id.isBlank() ? List.of() : plugin.recipes().inCategory(id);
        values.put("fc_category_name", label(categoryName(id), 30));
        int offset = browseOffset(values, Page.CATEGORY, recipes.size());
        for (int i = 0; i < CARDS; i++) {
            CraftRecipe recipe = offset + i < recipes.size() ? recipes.get(offset + i) : null;
            if (recipe == null) {
                showEntry(values, shown, i, null, null, "");
            } else {
                ItemStack result = recipeIcon(recipe);
                showEntry(values, shown, i, recipe.id(), result, recipeName(recipe, result));
            }
        }
    }

    private void showRecipe(Player player, CraftRecipe recipe, Map<String, String> values, Inventory[] shown) {
        values.put("fc_has_recipe", Boolean.toString(recipe != null));
        if (recipe == null) return;

        ItemStack result = recipeIcon(recipe);
        shown[RESULT] = display(result);
        values.put("fc_recipe_name", label(recipeName(recipe, result), 35));
        var files = plugin.files();
        var confirm = files.craftConfirm(files.craftMenu(recipe.category(), recipe), recipe);
        values.put("fc_confirm_tooltip", confirmTooltip(confirm.item()));
        values.put("fc_category_name", label(categoryName(recipe.category()), 26));
        values.put("fc_result_amount", recipe.noItem() ? "Action reward" :
                "x" + ItemSpec.parse(recipe.result()).amount());

        List<CraftRecipe> recipes = plugin.recipes().inCategory(recipe.category());
        int index = recipes.indexOf(recipe);
        values.put("fc_recipe_previous", Boolean.toString(index > 0));
        values.put("fc_recipe_next", Boolean.toString(index >= 0 && index + 1 < recipes.size()));
        values.put("fc_recipe_label", index < 0 ? "1 / 1" : (index + 1) + " / " + recipes.size());

        int pages = pages(recipe.requires().size(), INGREDIENTS);
        int ingredientPage = clamp(number(values.get(INGREDIENT_PAGE)), pages);
        values.put(INGREDIENT_PAGE, Integer.toString(ingredientPage));
        values.put("fc_ingredients_label", ingredientPage + " / " + pages);
        values.put("fc_ingredients_previous", Boolean.toString(ingredientPage > 1));
        values.put("fc_ingredients_next", Boolean.toString(ingredientPage < pages));
        values.put("fc_has_ingredients", Boolean.toString(!recipe.requires().isEmpty()));
        List<ItemStack> ingredients = menus.ingredientPreviews(player, recipe, (ingredientPage - 1) * INGREDIENTS, INGREDIENTS);
        for (int i = 0; i < INGREDIENTS; i++) {
            ItemStack stack = i < ingredients.size() ? ingredients.get(i) : null;
            shown[CARDS + i] = display(stack);
            values.put("fc_ingredient_present_" + i, Boolean.toString(shown[CARDS + i] != null));
        }
        boolean allowed = Conditions.pass(player, recipe.conditions(), plugin.placeholders());
        values.put("fc_status", recipe.oneTime() && !plugin.crafted().ready(player) ? "Loading crafting history" :
                recipe.oneTime() && plugin.crafted().has(player, recipe.id()) ? "Already crafted" :
                !allowed ? "Conditions not met" : recipe.conditions().isEmpty() ? "No extra conditions" : "Conditions met");
    }

    private static String confirmTooltip(ItemStack item) {
        var meta = item == null ? null : item.getItemMeta();
        if (meta == null) return "CRAFT";

        StringJoiner lines = new StringJoiner("\n");
        lines.add(meta.hasDisplayName() ? Text.legacy(meta.displayName()) : "CRAFT");
        List<Component> lore = meta.lore();
        if (lore != null) {
            for (Component line : lore) {
                lines.add("&r" + Text.legacy(line));
            }
        }
        return lines.toString();
    }

    private void click(ClickContext context, String action) {
        Player player = context.viewer();
        if (!ID.equals(context.dialogId()) || !available(player)) return;
        Page page = Page.from(null, context.get(VIEW));
        String category = context.get(CATEGORY);
        String[] args = action.split(" ", 2);
        switch (args[0]) {
            case "select" -> {
                int index = args.length == 2 ? number(args[1]) : -1;
                if (index < 0 || index >= CARDS) return;
                String id = context.get("fc_entry_" + index);
                if (page == Page.MAIN && plugin.files().resolveCategory(id) != null) {
                    context.set(CATEGORY, id);
                    context.set(Page.CATEGORY.pageKey, "1");
                    openPage(context, Page.CATEGORY);
                } else if (page == Page.CATEGORY && selectedRecipe(category, id) != null) {
                    selectRecipe(context, id);
                    openPage(context, Page.CRAFTING);
                } else {
                    context.refresh();
                }
            }
            case "previous", "next" -> {
                if (page == Page.CRAFTING) return;
                int delta = args[0].equals("previous") ? -1 : 1;
                turn(context, page.pageKey, delta);
            }
            case "ingredients-previous", "ingredients-next" -> {
                if (page != Page.CRAFTING) return;
                turn(context, INGREDIENT_PAGE, args[0].equals("ingredients-previous") ? -1 : 1);
            }
            case "recipe-previous", "recipe-next" -> {
                if (page != Page.CRAFTING) return;
                List<CraftRecipe> recipes = plugin.recipes().inCategory(category);
                int current = recipes.indexOf(selectedRecipe(category, context.get(RECIPE)));
                int next = current + (args[0].equals("recipe-previous") ? -1 : 1);
                if (current >= 0 && next >= 0 && next < recipes.size()) selectRecipe(context, recipes.get(next).id());
                context.refresh();
            }
            case "craft" -> {
                if (page != Page.CRAFTING) return;
                CraftRecipe recipe = selectedRecipe(category, context.get(RECIPE));
                Preview preview = previews.get(player.getUniqueId());
                if (recipe == null || preview == null || preview.recipe() != recipe) {
                    context.refresh();
                    return;
                }
                menus.craftRecipe(player, recipe);
                if (player.isOnline() && player.getOpenInventory().getTopInventory().getType() == InventoryType.CRAFTING) {
                    context.refresh();
                }
            }
            case "back" -> back(context, page, category,
                    page == Page.CRAFTING ? selectedRecipe(category, context.get(RECIPE)) : null);
            default -> { }
        }
    }

    private void back(ClickContext context, Page page, String category, CraftRecipe recipe) {
        MenuFrame frame = switch (page) {
            case MAIN -> plugin.files().mainMenu();
            case CATEGORY -> plugin.files().categoryMenu(category);
            case CRAFTING -> plugin.files().craftMenu(category, recipe);
        };
        if (frame != null && !frame.backActions().isEmpty()) {
            context.close();
            Player player = context.viewer();
            Actions.run(player, frame.backActions(), plugin.placeholders());
        } else if (page == Page.CRAFTING && category != null && !category.isBlank()) {
            openPage(context, Page.CATEGORY);
        } else if (page != Page.MAIN) {
            openPage(context, Page.MAIN);
        } else {
            context.close();
        }
    }

    private CraftRecipe selectedRecipe(String category, String id) {
        CraftRecipe recipe = plugin.recipes().get(id);
        return recipe != null && recipe.category().equalsIgnoreCase(category == null ? "" : category) ? recipe : null;
    }

    private void showEntry(Map<String, String> values, Inventory[] shown, int index, String id, ItemStack item, String name) {
        String key = "fc_entry_" + index;
        if (id == null) values.remove(key);
        else values.put(key, id);
        shown[index] = display(item);
        values.put("fc_entry_present_" + index, Boolean.toString(id != null));
        values.put("fc_entry_name_" + index, label(name, 13));
    }

    private String categoryName(String id) {
        for (var category : plugin.files().categories()) {
            if (category.id().equalsIgnoreCase(id)) return itemName(category.item(), id);
        }
        return id.isBlank() ? "Crafting" : title(id);
    }

    private ItemStack recipeIcon(CraftRecipe recipe) {
        ItemSpec item = ItemSpec.parse(recipe.result());
        return recipe.noItem() && !item.valid() ? new ItemStack(Material.KNOWLEDGE_BOOK) : item.display(plugin.mmoItems(), false);
    }

    private static String recipeName(CraftRecipe recipe, ItemStack icon) {
        if (recipe.noItem() && !ItemSpec.parse(recipe.result()).valid()) return title(recipe.id());
        return itemName(icon, recipe.id());
    }

    private static String itemName(ItemStack item, String fallback) {
        var meta = item.getItemMeta();
        if (meta != null) {
            Component name = meta.hasDisplayName() ? meta.displayName() : meta.itemName();
            if (name != null && !(name instanceof TranslatableComponent)) {
                String text = PlainTextComponentSerializer.plainText().serialize(name).strip();
                if (!text.isEmpty()) return text;
            }
        }
        return item.getType().isAir() ? title(fallback) : title(item.getType().name());
    }

    private static String title(String id) {
        String name = id.replace('_', ' ').replace('-', ' ').toLowerCase(Locale.ROOT);
        var result = new StringBuilder();
        for (String word : name.split(" +")) {
            if (word.isEmpty()) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    private String label(String text, int limit) {
        String line = text.replace('\n', ' ').replace('\r', ' ');
        int length = line.codePointCount(0, line.length());
        return dialogs.escape(length <= limit ? line : line.substring(0, line.offsetByCodePoints(0, limit - 1)) + "…");
    }

    private static void openPage(ClickContext context, Page page) {
        String previous = context.get(VIEW);
        context.set(VIEW, page.name());
        if (!context.page(page.id)) context.set(VIEW, previous);
    }

    private static void selectRecipe(ClickContext context, String id) {
        context.set(RECIPE, id);
        context.set(INGREDIENT_PAGE, "1");
    }

    private static void turn(ClickContext context, String key, int delta) {
        context.set(key, Integer.toString(number(context.get(key)) + delta));
        context.refresh();
    }

    private static int browseOffset(Map<String, String> values, Page view, int count) {
        int pages = pages(count, CARDS);
        int page = clamp(number(values.get(view.pageKey)), pages);
        values.put(view.pageKey, Integer.toString(page));
        values.put("fc_page_label", page + " / " + pages);
        values.put("fc_previous", Boolean.toString(page > 1));
        values.put("fc_next", Boolean.toString(page < pages));
        values.put("fc_empty", Boolean.toString(count == 0));
        return (page - 1) * CARDS;
    }

    private static int clamp(int value, int max) {
        return Math.max(1, Math.min(value, max));
    }

    private static int pages(int count, int size) {
        return count == 0 ? 1 : (count - 1) / size + 1;
    }

    private static int number(String value) {
        try {
            return value == null ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static Inventory display(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;
        ItemStack copy = item.clone();
        copy.setAmount(Math.clamp(item.getAmount(), 1, Math.max(1, item.getMaxStackSize())));
        Inventory inventory = Bukkit.createInventory(null, 9);
        inventory.setItem(0, copy);
        return inventory;
    }

    private void registerSlot(String name, int index) {
        boolean registered = dialogs.registerContainer(plugin, name, new DialogContainer() {
            @Override
            public Inventory inventory(Player player) {
                Preview shown = previews.get(player.getUniqueId());
                return shown == null ? null : shown.slots()[index];
            }

            @Override
            public boolean mayTake(Player viewer, int slot, ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPlace(Player viewer, int slot, ItemStack stack) {
                return false;
            }
        });
        if (!registered) plugin.getLogger().warning("DialogEngine rejected Crafting container: " + name);
    }

    @EventHandler
    public void onClose(DialogCloseEvent event) {
        if (ID.equals(event.getDialogId())) previews.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        previews.remove(event.getPlayer().getUniqueId());
    }

    private record Preview(Inventory[] slots, CraftRecipe recipe) {
    }

    private enum Page {
        MAIN("main", "fc_main_page"),
        CATEGORY("page_2", "fc_category_page"),
        CRAFTING("page_3", "");

        private final String id;
        private final String pageKey;

        Page(String id, String pageKey) {
            this.id = id;
            this.pageKey = pageKey;
        }

        private static Page from(String id, String requested) {
            for (Page page : values()) {
                if (id != null && (id.equals(page.id) || id.endsWith("." + page.id) || id.equals("studio:" + page.id))) {
                    return page;
                }
            }
            if (CATEGORY.name().equals(requested)) return CATEGORY;
            if (CRAFTING.name().equals(requested)) return CRAFTING;
            return MAIN;
        }
    }
}
