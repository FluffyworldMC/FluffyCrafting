package dev.fluffyworld.craft;

import dev.fluffyworld.FluffyCrafting;
import dev.fluffyworld.hook.MmoItemsHook;
import dev.fluffyworld.item.ItemSpec;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Crafter {

    public enum Result {
        SUCCESS,
        CONDITION,
        ITEMS,
        SOULBOUND,
        SPACE,
        RESULT_ITEM,
        ONCE,
        LOADING
    }

    private final FluffyCrafting plugin;

    public Crafter(FluffyCrafting plugin) {
        this.plugin = plugin;
    }

    public Result craft(Player player, CraftRecipe recipe) {
        if (recipe.oneTime()) {
            if (!plugin.crafted().ready(player)) {
                return Result.LOADING;
            }
            if (plugin.crafted().has(player, recipe.id())) {
                return Result.ONCE;
            }
        }
        if (!Conditions.pass(player, recipe.conditions(), plugin.placeholders())) {
            return Result.CONDITION;
        }
        ItemSpec result = ItemSpec.parse(recipe.result());
        if (!recipe.noItem() && !result.resolvable(plugin.mmoItems())) {
            return Result.RESULT_ITEM;
        }
        List<ItemSpec> needs = new ArrayList<>();
        for (String line : recipe.requires()) {
            if (line == null || line.isBlank()) {
                continue;
            }
            ItemSpec spec = ItemSpec.parse(line);
            if (!spec.valid()) {
                return Result.ITEMS;
            }
            needs.add(spec);
        }
        needs.sort(Comparator.comparingInt(ItemSpec::ingredientSpecificity).reversed());
        ItemStack[] storage = player.getInventory().getStorageContents();
        int[] remaining = new int[storage.length];
        for (int slot = 0; slot < storage.length; slot++) {
            ItemStack stack = storage[slot];
            remaining[slot] = stack == null || stack.getType().isAir() ? 0 : stack.getAmount();
        }
        MmoItemsHook.Soulbound[] owners = new MmoItemsHook.Soulbound[storage.length];
        boolean[] ownersChecked = new boolean[storage.length];
        boolean soulboundFound = false;
        int soulboundLevel = 0;
        Map<Integer, Integer> take = new HashMap<>();
        for (ItemSpec need : needs) {
            boolean blockedByOwner = false;
            int left = need.amount();
            for (int slot = 0; slot < storage.length && left > 0; slot++) {
                if (remaining[slot] <= 0 || storage[slot] == null) {
                    continue;
                }
                if (!need.matches(
                        storage[slot],
                        recipe.ignoreCustomModelData(),
                        recipe.ignoreEnchants(),
                        recipe.ignoreName(),
                        recipe.ignoreLore(),
                        plugin.mmoItems()
                )) {
                    continue;
                }
                MmoItemsHook.Soulbound owner = owner(slot, storage, owners, ownersChecked);
                if (owner != null && !owner.owner().equals(player.getUniqueId())) {
                    blockedByOwner = true;
                    continue;
                }
                int used = Math.min(remaining[slot], left);
                remaining[slot] -= used;
                left -= used;
                take.merge(slot, used, Integer::sum);
                if (owner != null) {
                    soulboundFound = true;
                    soulboundLevel = Math.max(soulboundLevel, owner.level());
                }
            }
            if (left > 0) {
                return blockedByOwner ? Result.SOULBOUND : Result.ITEMS;
            }
        }
        if (!recipe.noItem()) {
            ItemStack[] preview = copy(storage);
            apply(preview, take);
            List<ItemStack> giving = result.createStacks(plugin.mmoItems());
            if (soulboundFound || recipe.soulbound()) {
                MmoItemsHook.Soulbound owner = new MmoItemsHook.Soulbound(
                        player.getUniqueId(), player.getName(), soulboundFound ? soulboundLevel : 1);
                for (int index = 0; index < giving.size(); index++) {
                    ItemStack bound = plugin.mmoItems().bind(giving.get(index), owner);
                    if (bound == null) {
                        return Result.RESULT_ITEM;
                    }
                    giving.set(index, bound);
                }
            }
            if (!fits(preview, giving)) {
                return Result.SPACE;
            }
            apply(storage, take);
            player.getInventory().setStorageContents(storage);
            for (ItemStack stack : giving) {
                Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
                for (ItemStack extra : leftover.values()) {
                    player.getWorld().dropItem(player.getLocation(), extra);
                }
            }
        } else {
            apply(storage, take);
            player.getInventory().setStorageContents(storage);
        }
        Actions.run(player, recipe.actions(), plugin.placeholders());
        if (recipe.oneTime()) {
            plugin.crafted().mark(player, recipe.id());
        }
        return Result.SUCCESS;
    }

    private MmoItemsHook.Soulbound owner(
            int slot,
            ItemStack[] storage,
            MmoItemsHook.Soulbound[] owners,
            boolean[] ownersChecked
    ) {
        if (!ownersChecked[slot]) {
            ownersChecked[slot] = true;
            owners[slot] = plugin.mmoItems().owner(storage[slot]);
        }
        return owners[slot];
    }

    private static void apply(ItemStack[] storage, Map<Integer, Integer> take) {
        for (Map.Entry<Integer, Integer> entry : take.entrySet()) {
            ItemStack stack = storage[entry.getKey()];
            if (stack == null) {
                continue;
            }
            int left = stack.getAmount() - entry.getValue();
            if (left <= 0) {
                storage[entry.getKey()] = null;
            } else {
                stack.setAmount(left);
            }
        }
    }

    private static boolean fits(ItemStack[] storage, List<ItemStack> giving) {
        ItemStack[] copy = copy(storage);
        for (ItemStack give : giving) {
            if (give == null || give.getType().isAir()) {
                continue;
            }
            int left = give.getAmount();
            ItemStack one = give.clone();
            one.setAmount(1);
            int max = Math.max(1, one.getMaxStackSize());
            for (int slot = 0; slot < copy.length && left > 0; slot++) {
                ItemStack current = copy[slot];
                if (current == null || current.getType().isAir()) {
                    int place = Math.min(max, left);
                    ItemStack placed = one.clone();
                    placed.setAmount(place);
                    copy[slot] = placed;
                    left -= place;
                } else if (current.isSimilar(one) && current.getAmount() < max) {
                    int place = Math.min(max - current.getAmount(), left);
                    current.setAmount(current.getAmount() + place);
                    left -= place;
                }
            }
            if (left > 0) {
                return false;
            }
        }
        return true;
    }

    private static ItemStack[] copy(ItemStack[] storage) {
        ItemStack[] copy = new ItemStack[storage.length];
        for (int slot = 0; slot < storage.length; slot++) {
            copy[slot] = storage[slot] == null ? null : storage[slot].clone();
        }
        return copy;
    }
}
