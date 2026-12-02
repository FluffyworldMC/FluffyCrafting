package dev.fluffyworld.item;

import dev.fluffyworld.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ItemBuilder {

    private ItemBuilder() {
    }

    public static Map<String, Object> describeIcon(ItemStack stack, String displayName) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("material", stack.getType().name());
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            NamespacedKey model = meta.getItemModel();
            if (model != null) {
                item.put("item_model", model.toString());
            }
            if (meta.hasCustomModelData()) {
                item.put("custom_model_data", meta.getCustomModelData());
            }
        }
        item.put("display_name", displayName);
        return item;
    }

    public static ItemStack build(ConfigurationSection item, ConfigurationSection flagParent) {
        if (item == null) {
            return new ItemStack(Material.PAPER);
        }
        String materialName = item.getString("material", item.getString("id", "PAPER"));
        Material material = Material.matchMaterial(materialName == null ? "PAPER" : materialName);
        if (material == null || material.isAir()) {
            material = Material.PAPER;
        }
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (item.contains("custom_model_data")) {
            meta.setCustomModelData(item.getInt("custom_model_data"));
        }
        String model = item.getString("item_model");
        if (model != null) {
            NamespacedKey key = NamespacedKey.fromString(model.trim());
            if (key != null) {
                meta.setItemModel(key);
            }
        }
        String name = item.getString("display_name", item.getString("name"));
        if (name != null && !name.isBlank()) {
            meta.displayName(Text.component(name));
        }
        if (item.isList("lore")) {
            List<Component> lore = new ArrayList<>();
            for (String line : item.getStringList("lore")) {
                lore.add(Text.component(line));
            }
            meta.lore(lore);
        }
        List<String> flags = item.getStringList("item_flags");
        if (flags.isEmpty() && flagParent != null) {
            flags = flagParent.getStringList("item_flags");
        }
        for (String flagName : flags) {
            try {
                meta.addItemFlags(ItemFlag.valueOf(flagName.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                // ข้ามชื่อแฟล็กที่ไม่มีในเวอร์ชันนี้
            }
        }
        stack.setItemMeta(meta);
        return stack;
    }
}
