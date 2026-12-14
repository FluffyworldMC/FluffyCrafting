package dev.fluffyworld.item;

import dev.fluffyworld.FluffyCrafting;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class ItemTags {

    private ItemTags() {
    }

    public static ItemStack markTemplate(ItemStack stack, String raw) {
        ItemStack copy = stack.clone();
        copy.editPersistentDataContainer(data -> {
            data.set(key("template"), PersistentDataType.BYTE, (byte) 1);
            data.set(key("raw"), PersistentDataType.STRING, raw);
        });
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
        if (stack == null) {
            return false;
        }
        Byte value = stack.getPersistentDataContainer().get(key("template"), PersistentDataType.BYTE);
        return value != null && value == 1;
    }

    public static String storedRaw(ItemStack stack) {
        if (!isTemplate(stack)) {
            return null;
        }
        return stack.getPersistentDataContainer().get(key("raw"), PersistentDataType.STRING);
    }

    private static NamespacedKey key(String name) {
        return new NamespacedKey(FluffyCrafting.getInstance(), name);
    }
}
