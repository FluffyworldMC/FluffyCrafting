package dev.fluffyworld.item;

import dev.fluffyworld.FluffyCrafting;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class ItemTags {

    private ItemTags() {
    }

    public static ItemStack markTemplate(ItemStack stack, int amount, String type, String id, String raw) {
        ItemStack copy = stack.clone();
        ItemMeta meta = copy.getItemMeta();
        if (meta == null) {
            return copy;
        }
        var data = meta.getPersistentDataContainer();
        data.set(key("template"), PersistentDataType.BYTE, (byte) 1);
        data.set(key("amount"), PersistentDataType.INTEGER, amount);
        if (type != null && id != null) {
            data.set(key("mmo_type"), PersistentDataType.STRING, type);
            data.set(key("mmo_id"), PersistentDataType.STRING, id);
        }
        if (raw != null && !raw.isBlank()) {
            data.set(key("raw"), PersistentDataType.STRING, raw);
        }
        copy.setItemMeta(meta);
        return copy;
    }

    public static ItemStack markPlaceholder(ItemStack stack) {
        ItemStack copy = stack.clone();
        ItemMeta meta = copy.getItemMeta();
        if (meta == null) {
            return copy;
        }
        var data = meta.getPersistentDataContainer();
        data.set(key("template"), PersistentDataType.BYTE, (byte) 1);
        data.set(key("placeholder"), PersistentDataType.BYTE, (byte) 1);
        copy.setItemMeta(meta);
        return copy;
    }

    public static boolean isPlaceholder(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return false;
        }
        Byte value = stack.getItemMeta().getPersistentDataContainer().get(key("placeholder"), PersistentDataType.BYTE);
        return value != null && value == 1;
    }

    public static boolean isTemplate(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return false;
        }
        Byte value = stack.getItemMeta().getPersistentDataContainer().get(key("template"), PersistentDataType.BYTE);
        return value != null && value == 1;
    }

    public static Integer storedAmount(ItemStack stack) {
        if (!isTemplate(stack)) {
            return null;
        }
        return stack.getItemMeta().getPersistentDataContainer().get(key("amount"), PersistentDataType.INTEGER);
    }

    public static String storedRaw(ItemStack stack) {
        if (!isTemplate(stack)) {
            return null;
        }
        return stack.getItemMeta().getPersistentDataContainer().get(key("raw"), PersistentDataType.STRING);
    }

    public static String[] storedMmo(ItemStack stack) {
        if (!isTemplate(stack) || !stack.hasItemMeta()) {
            return null;
        }
        var data = stack.getItemMeta().getPersistentDataContainer();
        String type = data.get(key("mmo_type"), PersistentDataType.STRING);
        String id = data.get(key("mmo_id"), PersistentDataType.STRING);
        if (type == null || id == null || type.isBlank() || id.isBlank()) {
            return null;
        }
        return new String[]{type, id};
    }

    private static NamespacedKey key(String name) {
        return new NamespacedKey(FluffyCrafting.getInstance(), name);
    }
}
