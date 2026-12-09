package dev.fluffyworld.menu;

import dev.fluffyworld.FluffyCrafting;
import dev.fluffyworld.config.MenuFrame;
import dev.fluffyworld.config.PluginFiles;
import dev.fluffyworld.craft.CraftRecipe;
import dev.fluffyworld.craft.Crafter;
import dev.fluffyworld.craft.RecipeSettings;
import dev.fluffyworld.craft.RecipeStore;
import dev.fluffyworld.item.ItemSpec;
import dev.fluffyworld.item.ItemTags;
import dev.fluffyworld.util.Tasks;
import dev.fluffyworld.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.DragType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class Menus {

    private static final int CATEGORY_BUTTON = 1;
    private static final int RESULT_SLOT = 4;
    private static final int SAVE_BUTTON = 8;
    private static final int FIRST_INGREDIENT = 9;
    private static final int FIRST_SETTING = 45;
    private static final int PICKER_PAGE_SIZE = 45;

    private final FluffyCrafting plugin;
    private final Map<UUID, EditSession> pendingDialogs = new ConcurrentHashMap<>();
    private CraftStudioDialog studio;

    public Menus(FluffyCrafting plugin) {
        this.plugin = plugin;
    }

    public void enableStudio() {
        studio = new CraftStudioDialog(plugin, this);
    }

    public void openMain(Player player) {
        if (studio != null && studio.openMain(player)) return;
        MenuFrame frame = plugin.files().mainMenu();
        MenuHolder holder = new MenuHolder(MenuHolder.Kind.MAIN);
        Inventory inventory = inventory(player, holder, frame);
        drawMain(inventory, holder, frame);
        player.openInventory(inventory);
    }

    public void openCategory(Player player, String categoryId) {
        String resolved = plugin.files().resolveCategory(categoryId);
        if (resolved == null) {
            plugin.files().messages().send(player, "category-not-found", "category", categoryId);
            return;
        }
        MenuFrame frame = plugin.files().categoryMenu(resolved);
        if (frame == null) {
            plugin.files().messages().send(player, "menu-not-found", "category", resolved);
            return;
        }
        if (studio != null && studio.openCategory(player, resolved)) return;
        MenuHolder holder = new MenuHolder(MenuHolder.Kind.CATEGORY);
        holder.categoryId(resolved);
        Inventory inventory = inventory(player, holder, frame);
        drawCategory(inventory, holder, frame, resolved);
        player.openInventory(inventory);
    }

    public void openCraft(Player player, String categoryId, int index) {
        MenuFrame frame = plugin.files().craftMenu(categoryId);
        if (frame == null) {
            plugin.files().messages().send(player, "menu-not-found", "category", categoryId);
            plugin.sounds().play(player, "not-found");
            return;
        }
        List<CraftRecipe> recipes = plugin.recipes().inCategory(categoryId);
        if (recipes.isEmpty()) {
            plugin.files().messages().send(player, "recipe-not-found", "recipe", categoryId);
            plugin.sounds().play(player, "not-found");
            return;
        }
        int safeIndex = Math.floorMod(index, recipes.size());
        CraftRecipe recipe = recipes.get(safeIndex);
        frame = plugin.files().craftMenu(categoryId, recipe);
        if (frame == null) {
            plugin.files().messages().send(player, "menu-not-found", "category", categoryId);
            plugin.sounds().play(player, "not-found");
            return;
        }
        if (studio != null && studio.openRecipe(player, recipe)) return;
        MenuHolder holder = new MenuHolder(MenuHolder.Kind.CRAFT);
        holder.categoryId(categoryId);
        Inventory inventory = inventory(player, holder, frame);
        drawCraft(inventory, holder, frame, recipe, safeIndex, player);
        player.openInventory(inventory);
    }

    public void openCraftFile(Player player, CraftRecipe recipe) {
        if (recipe.category() != null && !recipe.category().isBlank()) {
            List<CraftRecipe> recipes = plugin.recipes().inCategory(recipe.category());
            for (int index = 0; index < recipes.size(); index++) {
                if (recipes.get(index).id().equalsIgnoreCase(recipe.id())) {
                    openCraft(player, recipe.category(), index);
                    return;
                }
            }
        }
        MenuFrame frame = plugin.files().craftMenu(recipe.category(), recipe);
        if (frame == null) {
            plugin.files().messages().send(player, "menu-not-found", "category", recipe.category());
            plugin.sounds().play(player, "not-found");
            return;
        }
        if (studio != null && studio.openRecipe(player, recipe)) return;
        MenuHolder holder = new MenuHolder(MenuHolder.Kind.CRAFT);
        holder.categoryId(recipe.category() == null ? "" : recipe.category());
        Inventory inventory = inventory(player, holder, frame);
        drawCraft(inventory, holder, frame, recipe, 0, player);
        player.openInventory(inventory);
    }

    public void openEdit(Player player, CraftRecipe recipe) {
        pendingDialogs.remove(player.getUniqueId());
        showEditor(player, new EditSession(recipe));
    }

    private void showEditor(Player player, EditSession session) {
        MenuHolder holder = new MenuHolder(MenuHolder.Kind.EDIT);
        holder.session(session);
        Inventory inventory = Bukkit.createInventory(holder, 54,
                Text.component("&eแก้ไขสูตร ").append(Component.text(session.original.id())));
        holder.inventory(inventory);
        holder.backSlot(0);
        inventory.setItem(0, editorButton(Material.ARROW, "&fออกจากการแก้ไข", "&7ยกเลิกการแก้ไขที่ยังไม่ได้บันทึก"));
        inventory.setItem(CATEGORY_BUTTON, editorButton(Material.BOOK, "&eเลือกหมวด",
                "&7หมวดปัจจุบัน &f" + (session.category.isBlank() ? "ยังไม่เลือก" : session.category)));
        for (RecipeEditorDialog dialog : RecipeEditorDialog.values()) {
            if (dialog != RecipeEditorDialog.ACTIONS || player.hasPermission(RecipeEditorDialog.ACTION_PERMISSION)) {
                inventory.setItem(dialog.slot, editorButton(dialog.icon, "&e" + dialog.title, "&7" + dialog.field));
            }
        }
        holder.confirmSlots().add(SAVE_BUTTON);
        paintSaveButton(inventory, false);

        holder.resultSlot(RESULT_SLOT);
        holder.editSlots().add(RESULT_SLOT);
        ItemStack result = session.result.isBlank()
                ? resultPlaceholder()
                : ItemSpec.parse(session.result).display(plugin.mmoItems(), false);
        inventory.setItem(RESULT_SLOT, result);

        ItemStack placeholder = ItemTags.markPlaceholder(editorButton(Material.GRAY_STAINED_GLASS_PANE,
                "&7ช่องวัตถุดิบ", "&7วางไอเทมที่ใช้คราฟต์"));
        holder.ingredientPlaceholder(placeholder);
        for (int slot = FIRST_INGREDIENT; slot < FIRST_SETTING; slot++) {
            holder.editSlots().add(slot);
            holder.ingredientSlots().add(slot);
            int index = slot - FIRST_INGREDIENT;
            ItemStack stack = index < session.requires.size()
                    ? ItemSpec.parse(session.requires.get(index)).display(plugin.mmoItems(), false)
                    : placeholder.clone();
            inventory.setItem(slot, stack);
        }

        int slot = FIRST_SETTING;
        for (String key : RecipeSettings.KEYS) {
            holder.settingSlots().put(slot, key);
            inventory.setItem(slot++, settingButton(key, session.settings.enabled(key)));
        }
        player.openInventory(inventory);
    }

    public void click(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof MenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (holder.savePending()) {
            return;
        }
        int raw = event.getRawSlot();
        ClickType click = event.getClick();
        if (holder.kind() == MenuHolder.Kind.EDIT && raw >= top.getSize()) {
            if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
                int bottomSlot = event.getSlot();
                later(player, () -> {
                    if (stillOpen(player, top)) {
                        shiftIntoEdit(player, holder, top, bottomSlot);
                    }
                });
                return;
            }
            if (click != ClickType.DOUBLE_CLICK) {
                event.setCancelled(false);
            }
            return;
        }
        if (holder.kind() == MenuHolder.Kind.EDIT && holder.ingredientSlots().contains(raw)) {
            if (ItemTags.isTemplate(top.getItem(raw))) {
                if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
                    return;
                }
                later(player, () -> {
                    if (stillOpen(player, top) && ItemTags.isTemplate(top.getItem(raw))) {
                        replaceTemplate(player, top, raw, click);
                    }
                });
                return;
            }
            if (click != ClickType.DOUBLE_CLICK) {
                event.setCancelled(false);
                later(player, () -> {
                    if (stillOpen(player, top)) {
                        showPlaceholder(holder, top, raw);
                    }
                });
            }
            return;
        }
        if (holder.kind() == MenuHolder.Kind.EDIT && raw == holder.resultSlot()) {
            if (activates(click)) {
                later(player, () -> {
                    if (stillOpen(player, top)) {
                        if (click.isShiftClick()) {
                            top.setItem(raw, resultPlaceholder());
                        } else {
                            placeHeldCopy(player, top, raw);
                        }
                    }
                });
            }
            return;
        }
        if (raw < 0 || raw >= top.getSize() || !activates(click)) {
            return;
        }
        int slot = event.getSlot();
        if (slot == holder.backSlot()) {
            later(player, () -> {
                if (stillOpen(player, top)) {
                    back(player, holder);
                }
            });
            return;
        }
        if (holder.kind() == MenuHolder.Kind.EDIT) {
            if (slot == CATEGORY_BUTTON) {
                later(player, () -> {
                    if (stillOpen(player, top) && !holder.savePending()) {
                        openCategoryPicker(player, holder, top);
                    }
                });
                return;
            }
            for (RecipeEditorDialog dialog : RecipeEditorDialog.values()) {
                if (slot == dialog.slot) {
                    later(player, () -> {
                        if (stillOpen(player, top) && !holder.savePending()) {
                            openEditorDialog(player, holder, top, dialog);
                        }
                    });
                    return;
                }
            }
            if (holder.settingSlots().containsKey(slot)) {
                toggleSetting(holder, top, slot);
                return;
            }
            if (holder.confirmSlots().contains(slot)) {
                holder.requestSave();
                later(player, () -> save(player, holder, top));
            }
            return;
        }
        if (holder.kind() == MenuHolder.Kind.PICK) {
            if (holder.nextSlots().contains(slot) || holder.previousSlots().contains(slot)) {
                boolean next = holder.nextSlots().contains(slot);
                later(player, () -> {
                    if (stillOpen(player, top)) {
                        turnPicker(holder, next);
                    }
                });
                return;
            }
            pickCategory(player, holder, slot);
            return;
        }
        if (holder.confirmSlots().contains(slot)) {
            later(player, () -> {
                if (stillOpen(player, top)) {
                    craft(player, holder);
                }
            });
            return;
        }
        if (holder.nextSlots().contains(slot) || holder.previousSlots().contains(slot)) {
            boolean next = holder.nextSlots().contains(slot);
            later(player, () -> {
                if (stillOpen(player, top)) {
                    turnPage(player, holder, next);
                }
            });
            return;
        }
        String category = holder.categorySlots().get(slot);
        if (category != null) {
            later(player, () -> openCategory(player, category));
            return;
        }
        String recipeId = holder.recipeSlots().get(slot);
        if (recipeId == null) {
            return;
        }
        List<CraftRecipe> recipes = plugin.recipes().inCategory(holder.categoryId());
        for (int index = 0; index < recipes.size(); index++) {
            if (recipes.get(index).id().equals(recipeId)) {
                int recipeIndex = index;
                later(player, () -> openCraft(player, holder.categoryId(), recipeIndex));
                return;
            }
        }
    }

    private void later(Player player, Runnable action) {
        FluffyCrafting.getScheduler().runTask(player, () -> {
            if (player.isOnline()) {
                action.run();
            }
        });
    }

    private static boolean stillOpen(Player player, Inventory inventory) {
        return player.getOpenInventory().getTopInventory() == inventory;
    }

    public void drag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof MenuHolder holder)) {
            return;
        }
        if (holder.kind() != MenuHolder.Kind.EDIT || holder.savePending()) {
            event.setCancelled(true);
            return;
        }
        int top = event.getView().getTopInventory().getSize();
        Inventory inventory = event.getView().getTopInventory();
        List<Integer> targets = new ArrayList<>();
        for (int raw : event.getRawSlots()) {
            if (raw >= top) {
                continue;
            }
            if (!holder.ingredientSlots().contains(raw)) {
                event.setCancelled(true);
                return;
            }
            if (empty(inventory.getItem(raw)) || ItemTags.isPlaceholder(inventory.getItem(raw))) {
                targets.add(raw);
            }
        }
        if (targets.isEmpty() || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        event.setCancelled(true);
        ItemStack cursor = event.getOldCursor() == null ? null : event.getOldCursor().clone();
        DragType type = event.getType();
        later(player, () -> {
            if (stillOpen(player, inventory) && player.getItemOnCursor().equals(cursor)) {
                targets.removeIf(slot -> !empty(inventory.getItem(slot)) && !ItemTags.isPlaceholder(inventory.getItem(slot)));
                spread(player, inventory, targets, cursor, type);
            }
        });
    }

    public void close(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder(false) instanceof MenuHolder holder)) {
            return;
        }
        if (holder.kind() == MenuHolder.Kind.PICK) {
            if (event.getReason() == InventoryCloseEvent.Reason.PLAYER && holder.markReturned()) {
                later(player, () -> {
                    if (editorCanReturn(player)) {
                        showEditor(player, holder.session());
                    }
                });
            }
            return;
        }
        if (holder.kind() != MenuHolder.Kind.EDIT || !holder.markReturned()) {
            return;
        }
        save(player, holder, event.getInventory());
        give(player, takePlayerItems(holder, event.getInventory()));
    }

    private void craft(Player player, MenuHolder holder) {
        CraftRecipe recipe = plugin.recipes().get(holder.recipeId());
        if (recipe == null) {
            plugin.files().messages().send(player, "recipe-not-found", "recipe", holder.recipeId());
            plugin.sounds().play(player, "not-found");
            return;
        }
        craftRecipe(player, recipe);
    }

    void craftRecipe(Player player, CraftRecipe recipe) {
        Crafter.Result result = plugin.crafter().craft(player, recipe);
        String key = switch (result) {
            case SUCCESS -> "craft-success";
            case CONDITION -> "craft-fail-condition";
            case ITEMS -> "craft-fail-items";
            case SOULBOUND -> "craft-fail-soulbound";
            case SPACE -> "craft-fail-space";
            case RESULT_ITEM -> "craft-fail-result";
            case ONCE -> "one-time-error";
            case LOADING -> "data-loading";
        };
        String sound = switch (result) {
            case SUCCESS -> "success";
            case CONDITION, SOULBOUND, ONCE, LOADING -> "condition";
            case ITEMS -> "missing-items";
            case SPACE -> "inventory-full";
            case RESULT_ITEM -> "not-found";
        };
        plugin.files().messages().send(player, key);
        plugin.sounds().play(player, sound);
        plugin.actions().run(player, "confirm-crafting");
        plugin.actions().run(player, key);
    }

    private void turnPage(Player player, MenuHolder holder, boolean next) {
        if (holder.kind() == MenuHolder.Kind.MAIN) {
            turnMain(player, holder, next);
            return;
        }
        if (holder.kind() == MenuHolder.Kind.CATEGORY) {
            turnCategory(player, holder, next);
            return;
        }
        List<CraftRecipe> recipes = plugin.recipes().inCategory(holder.categoryId());
        if (recipes.isEmpty()) {
            return;
        }
        int index = holder.recipeIndex() + (next ? 1 : -1);
        index = Math.floorMod(index, recipes.size());
        CraftRecipe recipe = recipes.get(index);
        MenuFrame frame = plugin.files().craftMenu(holder.categoryId(), recipe);
        if (frame == null) {
            return;
        }
        drawCraft(holder.getInventory(), holder, frame, recipe, index, player);
        player.updateInventory();
    }

    private void back(Player player, MenuHolder holder) {
        if (holder.kind() == MenuHolder.Kind.PICK) {
            if (holder.markReturned()) {
                showEditor(player, holder.session());
            }
            return;
        }
        if (holder.kind() == MenuHolder.Kind.EDIT) {
            player.closeInventory();
            return;
        }
        if (!holder.backActions().isEmpty()) {
            player.closeInventory();
            var actions = holder.backActions();
            Tasks.runPlayer(player, () -> {
                if (player.isOnline()) {
                    dev.fluffyworld.craft.Actions.run(player, actions, plugin.placeholders());
                }
            });
            return;
        }
        if (holder.kind() == MenuHolder.Kind.CRAFT) {
            openCategory(player, holder.categoryId());
            return;
        }
        if (holder.kind() == MenuHolder.Kind.CATEGORY) {
            openMain(player);
        }
    }

    private void save(Player player, MenuHolder holder, Inventory inventory) {
        if (!holder.beginSave()) {
            return;
        }
        EditSession session = holder.session();
        ItemStack result = inventory.getItem(holder.resultSlot());
        if (empty(result) || ItemTags.isPlaceholder(result)) {
            holder.finishSave();
            plugin.files().messages().send(player, "edit-need-result");
            return;
        }
        if (!player.hasPermission("fluffycrafting.edit")
                || (!session.actions.equals(session.original.actions())
                        && !player.hasPermission(RecipeEditorDialog.ACTION_PERMISSION))) {
            holder.finishSave();
            plugin.files().messages().send(player, "no-permission");
            return;
        }
        RecipeStore.Update update = readEditorItems(holder, inventory);
        paintSaveButton(inventory, true);
        Tasks.runAsync(() -> {
            try {
                CraftRecipe saved = plugin.recipes().update(session.original, update);
                later(player, () -> {
                    holder.finishSave();
                    if (stillOpen(player, inventory)) {
                        player.closeInventory();
                    }
                    String shown = saved.category().isBlank() ? "ยังไม่เลือก" : saved.category();
                    plugin.files().messages().send(player, "edit-saved", "name", saved.id(), "category", shown);
                });
            } catch (IOException | RuntimeException exception) {
                plugin.getLogger().log(Level.WARNING, "บันทึกสูตร " + session.original.id() + " ไม่สำเร็จ", exception);
                later(player, () -> {
                    holder.finishSave();
                    if (stillOpen(player, inventory)) {
                        paintSaveButton(inventory, false);
                    }
                    plugin.files().messages().send(player, "edit-fail");
                });
            }
        });
    }

    private static void paintSaveButton(Inventory inventory, boolean saving) {
        inventory.setItem(SAVE_BUTTON, saving
                ? editorButton(Material.CLOCK, "&eกำลังบันทึกสูตร")
                : editorButton(Material.GREEN_WOOL, "&aบันทึกสูตร", "&7เขียนการแก้ไขทั้งหมดลงไฟล์ YML"));
    }

    private EditSession collectEditorItems(MenuHolder holder, Inventory inventory) {
        RecipeStore.Update draft = readEditorItems(holder, inventory);
        EditSession session = holder.session();
        session.result = draft.result();
        session.requires = draft.requires();
        return session;
    }

    private RecipeStore.Update readEditorItems(MenuHolder holder, Inventory inventory) {
        EditSession session = holder.session();
        ItemStack result = inventory.getItem(holder.resultSlot());
        String resultSpec = empty(result) || ItemTags.isPlaceholder(result) ? "" : ItemSpec.write(result, plugin.mmoItems());
        List<String> requires = new ArrayList<>();
        for (int slot : holder.ingredientSlots()) {
            ItemStack ingredient = inventory.getItem(slot);
            if (!empty(ingredient) && !ItemTags.isPlaceholder(ingredient)) {
                requires.add(ItemSpec.write(ingredient, plugin.mmoItems()));
            }
        }
        int visible = Math.min(holder.ingredientSlots().size(), session.requires.size());
        requires.addAll(session.requires.subList(visible, session.requires.size()));
        return session.snapshot(resultSpec, List.copyOf(requires));
    }

    private static boolean releaseEditorItems(Player player, MenuHolder holder, Inventory inventory) {
        if (!holder.markReturned()) {
            return false;
        }
        give(player, takePlayerItems(holder, inventory));
        return true;
    }

    private void drawCraft(Inventory inventory, MenuHolder holder, MenuFrame frame, CraftRecipe recipe, int index,
            Player player) {
        inventory.clear();
        holder.clearButtons();
        holder.recipeIndex(index);
        holder.recipeId(recipe.id());
        paintChrome(inventory, holder, frame, recipe);
        int resultSlot = frame.resultSlot();
        holder.resultSlot(resultSlot);
        if (resultSlot >= 0) {
            inventory.setItem(resultSlot, ItemSpec.parse(recipe.result()).display(plugin.mmoItems(), false));
        }
        List<Integer> ingredientSlots = frame.ingredientSlots();
        int limit = ingredientSlots.size() - (ingredientSlots.contains(resultSlot) ? 1 : 0);
        List<ItemStack> ingredients = ingredientPreviews(player, recipe, 0, limit);
        int placed = 0;
        for (int slot : ingredientSlots) {
            if (slot == resultSlot) {
                continue;
            }
            holder.ingredientSlots().add(slot);
            if (placed < ingredients.size()) {
                inventory.setItem(slot, ingredients.get(placed));
                placed++;
            } else {
                ItemStack decor = frame.ingredientItem();
                if (decor != null) {
                    inventory.setItem(slot, decor);
                }
            }
        }
    }

    List<ItemStack> ingredientPreviews(Player player, CraftRecipe recipe, int start, int limit) {
        if (limit <= 0 || start >= recipe.requires().size()) return List.of();
        ItemSpec[] specs = recipe.requires().stream().map(ItemSpec::parse).toArray(ItemSpec[]::new);
        int[] required = new int[specs.length];
        int[] have = new int[specs.length];
        share(player, recipe, specs, required, have);
        List<ItemStack> result = new ArrayList<>();
        for (int i = start; i < Math.min(start + limit, specs.length); i++) {
            ItemStack shown = specs[i].display(plugin.mmoItems(), recipe.hideFlags());
            result.add(withAmount(shown, required[i], have[i]));
        }
        return result;
    }

    private void share(Player player, CraftRecipe recipe, ItemSpec[] specs, int[] required, int[] have) {
        boolean[] used = new boolean[specs.length];
        for (int i = 0; i < specs.length; i++) {
            if (used[i]) {
                continue;
            }
            int sum = 0;
            for (int j = i; j < specs.length; j++) {
                if (j != i && (used[j] || !same(recipe, specs[i], specs[j]))) {
                    continue;
                }
                used[j] = true;
                sum += specs[j].amount();
            }
            int owned = owned(player, specs[i], recipe);
            for (int j = i; j < specs.length; j++) {
                if (j == i || same(recipe, specs[i], specs[j])) {
                    required[j] = sum;
                    have[j] = owned;
                }
            }
        }
    }

    private boolean same(CraftRecipe recipe, ItemSpec left, ItemSpec right) {
        return left.sameIngredient(
                right,
                recipe.ignoreCustomModelData(),
                recipe.ignoreEnchants(),
                recipe.ignoreName(),
                recipe.ignoreLore()
        );
    }

    private ItemStack withAmount(ItemStack shown, int required, int owned) {
        String status = owned >= required ? "&a" : "&c";
        String line = plugin.files().messages().line("ingredient-amount",
                "status", status,
                "required", Integer.toString(required),
                "owned", Integer.toString(owned));
        ItemMeta meta = shown.getItemMeta();
        if (meta == null) {
            return shown;
        }
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.add(Text.component(line));
        meta.lore(lore);
        shown.setItemMeta(meta);
        return shown;
    }

    private int owned(Player player, ItemSpec spec, CraftRecipe recipe) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (spec.matches(stack, recipe.ignoreCustomModelData(), recipe.ignoreEnchants(), recipe.ignoreName(),
                    recipe.ignoreLore(), plugin.mmoItems())) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    private void paintChrome(Inventory inventory, MenuHolder holder, MenuFrame frame, CraftRecipe recipe) {
        ItemStack fill = frame.fillItem();
        if (fill != null) {
            for (int slot : frame.fillSlots()) {
                inventory.setItem(slot, fill.clone());
            }
        }
        if (frame.backSlot() >= 0 && frame.backItem() != null) {
            inventory.setItem(frame.backSlot(), frame.backItem());
            holder.backSlot(frame.backSlot());
            holder.backActions(frame.backActions());
        }
        MenuFrame.Button confirm = recipe == null ? new MenuFrame.Button(frame.confirmSlots(), frame.confirmItem())
                : plugin.files().craftConfirm(frame, recipe);
        placeButton(inventory, holder.confirmSlots(), confirm.slots(), confirm.item());
        placeButton(inventory, holder.nextSlots(), frame.nextSlots(), frame.nextItem());
        placeButton(inventory, holder.previousSlots(), frame.previousSlots(), frame.previousItem());
    }

    private void placeButton(Inventory inventory, Set<Integer> target, List<Integer> slots, ItemStack item) {
        if (item == null) {
            return;
        }
        for (int slot : slots) {
            inventory.setItem(slot, item.clone());
            target.add(slot);
        }
    }

    private void drawMain(Inventory inventory, MenuHolder holder, MenuFrame frame) {
        paintChrome(inventory, holder, frame, null);
        hidePager(inventory, holder, frame, placeCategories(inventory, holder, frame));
    }

    private void drawCategory(Inventory inventory, MenuHolder holder, MenuFrame frame, String categoryId) {
        paintChrome(inventory, holder, frame, null);
        hidePager(inventory, holder, frame, placePreviews(inventory, holder, frame, categoryId));
    }

    private void turnMain(Player player, MenuHolder holder, boolean next) {
        MenuFrame frame = plugin.files().mainMenu();
        int pageCount = categoryPageCount(frame, holder.getInventory().getSize());
        if (pageCount <= 1) {
            return;
        }
        holder.recipeIndex(Math.floorMod(holder.recipeIndex() + (next ? 1 : -1), pageCount));
        Inventory inventory = holder.getInventory();
        inventory.clear();
        holder.clearButtons();
        drawMain(inventory, holder, frame);
        player.updateInventory();
    }

    private void turnCategory(Player player, MenuHolder holder, boolean next) {
        MenuFrame frame = plugin.files().categoryMenu(holder.categoryId());
        if (frame == null) {
            return;
        }
        int pageCount = pages(plugin.recipes().inCategory(holder.categoryId()).size(), frame.previewSlots().size());
        if (pageCount <= 1) {
            return;
        }
        holder.recipeIndex(Math.floorMod(holder.recipeIndex() + (next ? 1 : -1), pageCount));
        Inventory inventory = holder.getInventory();
        inventory.clear();
        holder.clearButtons();
        drawCategory(inventory, holder, frame, holder.categoryId());
        player.updateInventory();
    }

    private int placeCategories(Inventory inventory, MenuHolder holder, MenuFrame frame) {
        Set<Integer> used = new HashSet<>();
        List<PluginFiles.CategoryIcon> automatic = new ArrayList<>();
        for (PluginFiles.CategoryIcon icon : plugin.files().categories()) {
            Integer slot = icon.slot();
            if (slot != null && slot >= 0 && slot < inventory.getSize() && used.add(slot)) {
                inventory.setItem(slot, icon.item().clone());
                holder.categorySlots().put(slot, icon.id());
            } else {
                automatic.add(icon);
            }
        }
        List<Integer> free = freeSlots(frame.categorySlots(), used, inventory.getSize());
        int pageCount = pages(automatic.size(), free.size());
        int page = pageCount <= 1 ? 0 : Math.floorMod(holder.recipeIndex(), pageCount);
        holder.recipeIndex(page);
        int start = free.isEmpty() ? 0 : page * free.size();
        for (int index = 0; index < free.size() && start + index < automatic.size(); index++) {
            int slot = free.get(index);
            PluginFiles.CategoryIcon icon = automatic.get(start + index);
            inventory.setItem(slot, icon.item().clone());
            holder.categorySlots().put(slot, icon.id());
        }
        return pageCount;
    }

    private int placePreviews(Inventory inventory, MenuHolder holder, MenuFrame frame, String categoryId) {
        List<CraftRecipe> recipes = plugin.recipes().inCategory(categoryId);
        List<Integer> slots = frame.previewSlots();
        int pageCount = pages(recipes.size(), slots.size());
        int page = pageCount <= 1 ? 0 : Math.floorMod(holder.recipeIndex(), pageCount);
        holder.recipeIndex(page);
        int start = slots.isEmpty() ? 0 : page * slots.size();
        for (int index = 0; index < slots.size(); index++) {
            int slot = slots.get(index);
            int recipeIndex = start + index;
            if (recipeIndex < recipes.size()) {
                CraftRecipe recipe = recipes.get(recipeIndex);
                inventory.setItem(slot, ItemSpec.parse(recipe.result()).display(plugin.mmoItems(), false));
                holder.recipeSlots().put(slot, recipe.id());
            } else {
                ItemStack decor = frame.previewItem();
                if (decor != null) {
                    inventory.setItem(slot, decor);
                }
            }
        }
        return pageCount;
    }

    private int categoryPageCount(MenuFrame frame, int size) {
        Set<Integer> used = new HashSet<>();
        int automatic = 0;
        for (PluginFiles.CategoryIcon icon : plugin.files().categories()) {
            Integer slot = icon.slot();
            if (slot != null && slot >= 0 && slot < size && used.add(slot)) {
                continue;
            }
            automatic++;
        }
        return pages(automatic, freeSlots(frame.categorySlots(), used, size).size());
    }

    private static List<Integer> freeSlots(List<Integer> slots, Set<Integer> used, int size) {
        List<Integer> free = new ArrayList<>();
        for (int slot : slots) {
            if (slot >= 0 && slot < size && used.add(slot)) {
                free.add(slot);
            }
        }
        return free;
    }

    private static int pages(int count, int pageSize) {
        if (pageSize <= 0 || count <= 0) {
            return 1;
        }
        return Math.max(1, (count + pageSize - 1) / pageSize);
    }

    private void hidePager(Inventory inventory, MenuHolder holder, MenuFrame frame, int pageCount) {
        if (pageCount > 1) {
            return;
        }
        ItemStack fill = frame.fillItem();
        for (int slot : new ArrayList<>(holder.nextSlots())) {
            inventory.setItem(slot, fill == null ? null : fill.clone());
        }
        for (int slot : new ArrayList<>(holder.previousSlots())) {
            inventory.setItem(slot, fill == null ? null : fill.clone());
        }
        holder.nextSlots().clear();
        holder.previousSlots().clear();
    }

    private void toggleSetting(MenuHolder holder, Inventory inventory, int slot) {
        String key = holder.settingSlots().get(slot);
        RecipeSettings settings = holder.session().settings;
        settings.toggle(key);
        inventory.setItem(slot, settingButton(key, settings.enabled(key)));
    }

    private static ItemStack editorButton(Material material, String name, String... lines) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Text.component(name));
        List<Component> lore = new ArrayList<>();
        for (String line : lines) {
            lore.add(Text.component(line));
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private static ItemStack resultPlaceholder() {
        return ItemTags.markPlaceholder(editorButton(Material.BARRIER,
                "&7ไอเทมผลลัพธ์", "&7ถือไอเทมในมือหลักแล้วคลิก"));
    }

    private ItemStack settingButton(String key, boolean enabled) {
        ItemStack stack = new ItemStack(enabled ? Material.LIME_DYE : Material.GRAY_DYE);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        meta.setCustomModelData(0);
        meta.displayName(Text.component((enabled ? "&a" : "&7") + settingName(key)));
        meta.lore(List.of(
                Text.component(enabled ? "&aเปิด" : "&7ปิด"),
                Text.component("&7" + settingHint(key, enabled)),
                Text.component("&7คลิกเพื่อสลับ")));
        stack.setItemMeta(meta);
        return stack;
    }

    private static String settingName(String key) {
        return switch (key) {
            case RecipeSettings.HIDE_FLAGS -> "ซ่อนแฟล็ก";
            case RecipeSettings.IGNORE_CMD -> "ไม่สนโมเดล";
            case RecipeSettings.IGNORE_ENCHANTS -> "ไม่สนเอนชานต์";
            case RecipeSettings.IGNORE_NAME -> "ไม่สนชื่อ";
            case RecipeSettings.IGNORE_LORE -> "ไม่สน lore";
            case RecipeSettings.ONE_TIME -> "คราฟต์ครั้งเดียว";
            case RecipeSettings.NO_ITEM -> "ไม่ให้ไอเทมผล";
            case RecipeSettings.SOULBOUND -> "ติด soulbound";
            default -> key;
        };
    }

    private static String settingHint(String key, boolean enabled) {
        if (RecipeSettings.HIDE_FLAGS.equals(key)) {
            return enabled ? "ซ่อนแฟล็กบนไอคอนวัตถุดิบ" : "แสดงแฟล็กของวัตถุดิบ";
        }
        if (RecipeSettings.ONE_TIME.equals(key)) {
            return enabled ? "ผู้เล่นคราฟต์สูตรนี้ได้ครั้งเดียว" : "คราฟต์ซ้ำได้";
        }
        if (RecipeSettings.NO_ITEM.equals(key)) {
            return enabled ? "ไม่ให้ไอเทมผล ใช้คำสั่งตอนคราฟต์" : "ให้ไอเทมผลตามปกติ";
        }
        if (RecipeSettings.SOULBOUND.equals(key)) {
            return enabled ? "ไอเทมผล MMOItems ผูกกับผู้เล่น" : "ไอเทมผลไม่ผูกกับผู้เล่น";
        }
        return enabled ? "ไม่สนค่านี้บนวัตถุดิบ" : "ของในกระเป๋าต้องตรงกับวัตถุดิบ";
    }

    private void openCategoryPicker(Player player, MenuHolder edit, Inventory inventory) {
        if (plugin.files().categories().isEmpty()) {
            plugin.files().messages().send(player, "no-category");
            return;
        }
        EditSession session = collectEditorItems(edit, inventory);
        if (!releaseEditorItems(player, edit, inventory)) {
            return;
        }
        MenuHolder holder = new MenuHolder(MenuHolder.Kind.PICK);
        holder.session(session);
        Inventory picker = Bukkit.createInventory(holder, 54, Text.component("&eเลือกหมวด"));
        holder.inventory(picker);
        drawCategoryPicker(holder);
        player.openInventory(picker);
    }

    private void drawCategoryPicker(MenuHolder holder) {
        Inventory inventory = holder.getInventory();
        inventory.clear();
        holder.clearButtons();
        List<PluginFiles.CategoryIcon> categories = plugin.files().categories();
        int pageCount = pages(categories.size(), PICKER_PAGE_SIZE);
        int page = Math.floorMod(holder.recipeIndex(), pageCount);
        holder.recipeIndex(page);
        int start = page * PICKER_PAGE_SIZE;
        for (int index = start; index < categories.size() && index - start < PICKER_PAGE_SIZE; index++) {
            PluginFiles.CategoryIcon icon = categories.get(index);
            int slot = index - start;
            inventory.setItem(slot, icon.item());
            holder.categorySlots().put(slot, icon.id());
        }
        holder.backSlot(45);
        inventory.setItem(45, editorButton(Material.ARROW, "&fกลับไปแก้สูตร"));
        if (pageCount > 1) {
            placeButton(inventory, holder.previousSlots(), List.of(48), editorButton(Material.ARROW, "&eหน้าก่อน"));
            placeButton(inventory, holder.nextSlots(), List.of(50), editorButton(Material.ARROW, "&eหน้าถัดไป"));
        }
    }

    private void turnPicker(MenuHolder holder, boolean next) {
        holder.recipeIndex(holder.recipeIndex() + (next ? 1 : -1));
        drawCategoryPicker(holder);
    }

    private void pickCategory(Player player, MenuHolder holder, int slot) {
        String category = holder.categorySlots().get(slot);
        if (category == null) {
            return;
        }
        EditSession session = holder.session();
        session.category = category;
        plugin.files().messages().send(player, "edit-category", "category", category);
        later(player, () -> {
            if (stillOpen(player, holder.getInventory()) && holder.markReturned()) {
                showEditor(player, session);
            }
        });
    }

    private static boolean editorCanReturn(Player player) {
        InventoryType type = player.getOpenInventory().getTopInventory().getType();
        return type == InventoryType.CRAFTING || type == InventoryType.CREATIVE;
    }

    private void openEditorDialog(Player player, MenuHolder holder, Inventory inventory, RecipeEditorDialog dialog) {
        if (!player.hasPermission("fluffycrafting.edit")
                || (dialog == RecipeEditorDialog.ACTIONS && !player.hasPermission(RecipeEditorDialog.ACTION_PERMISSION))) {
            plugin.files().messages().send(player, "no-permission");
            return;
        }
        EditSession session = collectEditorItems(holder, inventory);
        UUID playerId = player.getUniqueId();
        var form = dialog.create(player, session, response -> later(player, () -> {
            if (!pendingDialogs.remove(playerId, session) || !editorCanReturn(player)) {
                return;
            }
            if (!player.hasPermission("fluffycrafting.edit")) {
                plugin.files().messages().send(player, "no-permission");
                return;
            }
            if (response != null) {
                if (dialog == RecipeEditorDialog.ACTIONS && !player.hasPermission(RecipeEditorDialog.ACTION_PERMISSION)) {
                    plugin.files().messages().send(player, "no-permission");
                } else {
                    String error = dialog.apply(session, response);
                    if (error != null) {
                        plugin.files().messages().send(player, "edit-invalid-input", "error", error);
                    } else {
                        plugin.files().messages().send(player, "edit-draft-updated");
                    }
                }
            }
            showEditor(player, session);
        }));
        if (releaseEditorItems(player, holder, inventory)) {
            player.closeInventory();
            pendingDialogs.put(playerId, session);
            player.showDialog(form);
        }
    }

    void forgetEditor(Player player) {
        pendingDialogs.remove(player.getUniqueId());
    }

    private void placeHeldCopy(Player player, Inventory inventory, int slot) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (empty(hand)) {
            plugin.files().messages().send(player, "hold-item");
            return;
        }
        ItemStack current = inventory.getItem(slot);
        if (!empty(current) && !ItemTags.isTemplate(current)) {
            give(player, List.of(current.clone()));
        }
        ItemStack copy = hand.clone();
        String[] mmo = plugin.mmoItems().read(copy);
        String type = mmo == null ? null : mmo[0];
        String id = mmo == null ? null : mmo[1];
        inventory.setItem(slot, ItemTags.markTemplate(copy, copy.getAmount(), type, id, null));
    }

    private void replaceTemplate(Player player, Inventory inventory, int slot, ClickType click) {
        ItemStack current = inventory.getItem(slot);
        ItemStack cursor = player.getItemOnCursor();
        if (empty(cursor)) {
            if (!ItemTags.isPlaceholder(current)) {
                inventory.setItem(slot, null);
                showPlaceholder(holderOf(inventory), inventory, slot);
            }
            return;
        }
        if (click == ClickType.RIGHT) {
            ItemStack one = cursor.clone();
            one.setAmount(1);
            inventory.setItem(slot, one);
            if (cursor.getAmount() <= 1) {
                player.setItemOnCursor(null);
            } else {
                ItemStack left = cursor.clone();
                left.setAmount(cursor.getAmount() - 1);
                player.setItemOnCursor(left);
            }
            return;
        }
        inventory.setItem(slot, cursor.clone());
        player.setItemOnCursor(null);
    }

    private void showPlaceholder(MenuHolder holder, Inventory inventory, int slot) {
        if (holder == null || !empty(inventory.getItem(slot))) {
            return;
        }
        ItemStack placeholder = holder.ingredientPlaceholder();
        if (placeholder != null) {
            inventory.setItem(slot, placeholder);
        }
    }

    private static MenuHolder holderOf(Inventory inventory) {
        return inventory.getHolder(false) instanceof MenuHolder holder ? holder : null;
    }

    private void spread(Player player, Inventory inventory, List<Integer> targets, ItemStack cursor, DragType type) {
        if (empty(cursor) || targets.isEmpty()) {
            return;
        }
        int left = cursor.getAmount();
        if (type == DragType.SINGLE) {
            for (int slot : targets) {
                if (left <= 0) {
                    break;
                }
                ItemStack one = cursor.clone();
                one.setAmount(1);
                inventory.setItem(slot, one);
                left--;
            }
        } else {
            int usedSlots = Math.min(targets.size(), left);
            int each = left / usedSlots;
            for (int index = 0; index < usedSlots; index++) {
                ItemStack part = cursor.clone();
                part.setAmount(each);
                inventory.setItem(targets.get(index), part);
            }
            left -= each * usedSlots;
        }
        if (left <= 0) {
            player.setItemOnCursor(null);
            return;
        }
        ItemStack remain = cursor.clone();
        remain.setAmount(left);
        player.setItemOnCursor(remain);
    }

    private void shiftIntoEdit(Player player, MenuHolder holder, Inventory top, int bottomSlot) {
        ItemStack moving = player.getInventory().getItem(bottomSlot);
        if (empty(moving)) {
            return;
        }
        int destination = -1;
        int templateSlot = -1;
        for (int slot : holder.editSlots()) {
            if (slot == holder.resultSlot()) {
                continue;
            }
            ItemStack there = top.getItem(slot);
            if (empty(there)) {
                destination = slot;
                break;
            }
            if (templateSlot < 0 && ItemTags.isTemplate(there)) {
                templateSlot = slot;
            } else if (!ItemTags.isTemplate(there) && there.isSimilar(moving)
                    && there.getAmount() < there.getMaxStackSize()) {
                destination = slot;
                break;
            }
        }
        if (destination < 0) {
            destination = templateSlot;
        }
        if (destination < 0) {
            return;
        }
        ItemStack there = top.getItem(destination);
        if (!ItemTags.isTemplate(there) && !empty(there) && there.isSimilar(moving)) {
            int room = there.getMaxStackSize() - there.getAmount();
            int moved = Math.min(room, moving.getAmount());
            ItemStack stacked = there.clone();
            stacked.setAmount(there.getAmount() + moved);
            top.setItem(destination, stacked);
            shrink(player, bottomSlot, moving, moved);
            return;
        }
        top.setItem(destination, moving.clone());
        player.getInventory().setItem(bottomSlot, null);
    }

    private static void shrink(Player player, int bottomSlot, ItemStack moving, int moved) {
        int left = moving.getAmount() - moved;
        if (left <= 0) {
            player.getInventory().setItem(bottomSlot, null);
            return;
        }
        ItemStack remain = moving.clone();
        remain.setAmount(left);
        player.getInventory().setItem(bottomSlot, remain);
    }

    private static List<ItemStack> takePlayerItems(MenuHolder holder, Inventory inventory) {
        List<ItemStack> items = new ArrayList<>();
        for (int slot : holder.editSlots()) {
            ItemStack stack = inventory.getItem(slot);
            inventory.setItem(slot, null);
            if (!empty(stack) && !ItemTags.isTemplate(stack)) {
                items.add(stack.clone());
            }
        }
        return items;
    }

    private static void give(Player player, List<ItemStack> items) {
        for (ItemStack stack : items) {
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
            for (ItemStack extra : leftover.values()) {
                player.getWorld().dropItem(player.getLocation(), extra);
            }
        }
    }

    private Inventory inventory(Player player, MenuHolder holder, MenuFrame frame) {
        String title = frame.title();
        if (holder.categoryId() != null && !holder.categoryId().isEmpty()) {
            title = title.replace("{category}", holder.categoryId());
        }
        String resolvedTitle = plugin.placeholders().apply(player, title);
        Inventory inventory = Bukkit.createInventory(holder, frame.size(), Text.component(resolvedTitle));
        holder.inventory(inventory);
        return inventory;
    }

    private static boolean activates(ClickType click) {
        return click == ClickType.LEFT
                || click == ClickType.RIGHT
                || click == ClickType.SHIFT_LEFT
                || click == ClickType.SHIFT_RIGHT;
    }

    private static boolean empty(ItemStack stack) {
        return stack == null || stack.getType().isAir() || stack.getAmount() <= 0;
    }
}
