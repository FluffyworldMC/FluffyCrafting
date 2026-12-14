package dev.fluffyworld.item;

import dev.fluffyworld.hook.MmoItemsHook;
import dev.fluffyworld.util.Text;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ItemSpec {

    public enum Mode {
        VANILLA,
        ITEM_STACK,
        MMO,
        MMO_ID,
        INVALID
    }

    private static final String ITEM_STACK_PREFIX = "itemstack;";

    private final Mode mode;
    private final String raw;
    private final Material material;
    private final String type;
    private final String id;
    private final int amount;
    private final Integer customModelData;
    private final NamespacedKey itemModel;
    private final String displayName;
    private final List<String> lore;
    private final Map<Enchantment, Integer> enchants;
    private final ItemStack itemStack;

    private ItemSpec(
            Mode mode,
            String raw,
            Material material,
            String type,
            String id,
            int amount,
            Integer customModelData,
            NamespacedKey itemModel,
            String displayName,
            List<String> lore,
            Map<Enchantment, Integer> enchants,
            ItemStack itemStack
    ) {
        this.mode = mode;
        this.raw = raw;
        this.material = material;
        this.type = type;
        this.id = id;
        this.amount = amount;
        this.customModelData = customModelData;
        this.itemModel = itemModel;
        this.displayName = displayName;
        this.lore = lore;
        this.enchants = enchants;
        this.itemStack = itemStack;
    }

    public static ItemSpec parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return invalid(raw);
        }
        String value = raw.trim();
        if (isItemStackSpec(value)) {
            return parseItemStack(value);
        }
        List<String> parts = split(value);
        if (parts.isEmpty()) {
            return invalid(raw);
        }
        NamespacedKey itemModel = null;
        for (int i = 1; i < parts.size(); i++) {
            String part = parts.get(i);
            if (part.toLowerCase(Locale.ROOT).startsWith("item_model=")) {
                itemModel = NamespacedKey.fromString(part.substring("item_model=".length()).trim());
                if (itemModel == null) {
                    return invalid(raw);
                }
                parts.remove(i--);
            }
        }
        if (parts.get(0).equalsIgnoreCase("mmoitems")) {
            return parseMmo(raw, parts, itemModel);
        }
        Material material = Material.matchMaterial(parts.get(0));
        if (material == null || material.isAir()) {
            return invalid(raw);
        }
        int amount = 1;
        Integer cmd = null;
        String name = null;
        List<String> lore = null;
        Map<Enchantment, Integer> enchants = null;
        for (int i = 1; i < parts.size(); i++) {
            String part = parts.get(i);
            if (part.toLowerCase(Locale.ROOT).startsWith("cmd=")) {
                try {
                    cmd = Integer.parseInt(part.substring(4).trim());
                } catch (NumberFormatException exception) {
                    return invalid(raw);
                }
            } else if (part.toLowerCase(Locale.ROOT).startsWith("name=")) {
                name = part.substring(5);
            } else if (part.toLowerCase(Locale.ROOT).startsWith("lore=")) {
                if (lore == null) {
                    lore = new ArrayList<>();
                }
                lore.add(part.substring(5));
            } else if (part.toLowerCase(Locale.ROOT).startsWith("ench=")) {
                enchants = parseEnchants(part.substring(5));
            } else {
                try {
                    amount = Math.max(1, Integer.parseInt(part));
                } catch (NumberFormatException exception) {
                    return invalid(raw);
                }
            }
        }
        return new ItemSpec(Mode.VANILLA, raw, material, null, null, amount, cmd, itemModel, name, lore, enchants, null);
    }

    private static boolean isItemStackSpec(String value) {
        return value.regionMatches(true, 0, ITEM_STACK_PREFIX, 0, ITEM_STACK_PREFIX.length());
    }

    private static ItemSpec parseItemStack(String raw) {
        int separator = raw.indexOf(';', ITEM_STACK_PREFIX.length());
        if (separator < 0) {
            return invalid(raw);
        }
        try {
            int amount = Integer.parseInt(raw.substring(ITEM_STACK_PREFIX.length(), separator).trim());
            if (amount < 1) {
                return invalid(raw);
            }
            ItemStack stack = ItemStack.deserializeBytes(Base64.getDecoder().decode(raw.substring(separator + 1).trim()));
            if (stack.isEmpty()) {
                return invalid(raw);
            }
            stack.setAmount(1);
            return new ItemSpec(Mode.ITEM_STACK, raw, stack.getType(), null, null, amount, null, null, null, null, null, stack);
        } catch (RuntimeException exception) {
            // Base64 หรือข้อมูล NBT ไม่ถูกต้อง
            return invalid(raw);
        }
    }

    private static ItemSpec parseMmo(String raw, List<String> parts, NamespacedKey itemModel) {
        if (parts.size() == 2) {
            return new ItemSpec(Mode.MMO_ID, raw, null, null, parts.get(1), 1, null, itemModel, null, null, null, null);
        }
        if (parts.size() == 3 || parts.size() == 4) {
            int amount = 1;
            if (parts.size() == 4) {
                try {
                    amount = Math.max(1, Integer.parseInt(parts.get(3)));
                } catch (NumberFormatException exception) {
                    return invalid(raw);
                }
            }
            if (parts.get(1).isBlank() || parts.get(2).isBlank()) {
                return invalid(raw);
            }
            return new ItemSpec(Mode.MMO, raw, null, parts.get(1), parts.get(2), amount, null, itemModel, null, null, null, null);
        }
        return invalid(raw);
    }

    public static String write(ItemStack stack, MmoItemsHook hook) {
        String stored = ItemTags.storedRaw(stack);
        if (stored != null) {
            return stored;
        }
        int amount = Math.max(1, stack.getAmount());
        String[] mmo = hook.read(stack);
        if (mmo != null) {
            return "mmoitems;" + mmo[0] + ";" + mmo[1] + ";" + amount;
        }
        ItemStack plain = new ItemStack(stack.getType());
        if (stack.isSimilar(plain)) {
            return stack.getType().name() + ";" + amount;
        }
        ItemStack one = stack.asOne();
        return ITEM_STACK_PREFIX + amount + ";" + Base64.getEncoder().encodeToString(one.serializeAsBytes());
    }

    public int amount() {
        return amount;
    }

    public boolean valid() {
        return mode != Mode.INVALID;
    }

    public int ingredientSpecificity() {
        if (mode == Mode.ITEM_STACK) {
            return 2;
        }
        return itemModel == null ? 0 : 1;
    }

    public boolean matches(
            ItemStack stack,
            boolean ignoreCmd,
            boolean ignoreEnchants,
            boolean ignoreName,
            boolean ignoreLore,
            MmoItemsHook hook
    ) {
        if (!valid() || stack == null || stack.getType().isAir()) {
            return false;
        }
        if (mode == Mode.ITEM_STACK) {
            return matchesItemStack(stack, ignoreCmd, ignoreEnchants, ignoreName, ignoreLore);
        }
        if (mode == Mode.VANILLA && stack.getType() != material) {
            return false;
        }
        if (mode == Mode.MMO || mode == Mode.MMO_ID) {
            if (itemModel != null && !itemModel.equals(itemModelOf(stack.getItemMeta()))) {
                return false;
            }
            String[] read = hook.read(stack);
            if (read == null) {
                return false;
            }
            if (mode == Mode.MMO_ID) {
                return read[1].equalsIgnoreCase(id);
            }
            return read[0].equalsIgnoreCase(type) && read[1].equalsIgnoreCase(id);
        }
        ItemMeta meta = stack.getItemMeta();
        if (!Objects.equals(itemModel, itemModelOf(meta)) || hook.read(stack) != null) {
            return false;
        }
        if (!ignoreCmd) {
            int have = 0;
            if (meta != null && meta.hasCustomModelData()) {
                have = meta.getCustomModelData();
            }
            int want = customModelData == null ? 0 : customModelData;
            if (have != want) {
                return false;
            }
        }
        if (!ignoreEnchants && !enchantsOf(stack).equals(enchants == null ? Map.of() : enchants)) {
            return false;
        }
        if (!ignoreName) {
            String have = meta != null && meta.hasDisplayName() ? Text.legacy(meta.displayName()) : "";
            String want = displayName == null ? "" : displayName;
            if (!have.equals(want)) {
                return false;
            }
        }
        if (!ignoreLore && !loreOf(meta).equals(lore == null ? List.of() : lore)) {
            return false;
        }
        return true;
    }

    private static NamespacedKey itemModelOf(ItemMeta meta) {
        return meta == null ? null : meta.getItemModel();
    }

    public boolean sameIngredient(
            ItemSpec other,
            boolean ignoreCmd,
            boolean ignoreEnchants,
            boolean ignoreName,
            boolean ignoreLore
    ) {
        if (other == null || !valid() || !other.valid() || mode != other.mode || !Objects.equals(itemModel, other.itemModel)) {
            return false;
        }
        if (mode == Mode.ITEM_STACK) {
            return matchesItemStack(other.itemStack, ignoreCmd, ignoreEnchants, ignoreName, ignoreLore);
        }
        if (mode == Mode.MMO_ID) {
            return id.equalsIgnoreCase(other.id);
        }
        if (mode == Mode.MMO) {
            return type.equalsIgnoreCase(other.type) && id.equalsIgnoreCase(other.id);
        }
        if (material != other.material) {
            return false;
        }
        if (!ignoreCmd && cmd() != other.cmd()) {
            return false;
        }
        if (!ignoreEnchants && !enchantMap().equals(other.enchantMap())) {
            return false;
        }
        if (!ignoreName && !name().equals(other.name())) {
            return false;
        }
        return ignoreLore || loreLines().equals(other.loreLines());
    }

    private boolean matchesItemStack(
            ItemStack stack, boolean ignoreCmd, boolean ignoreEnchants, boolean ignoreName, boolean ignoreLore
    ) {
        if (stack.getType() != material) {
            return false;
        }
        Set<DataComponentType> excluded = new HashSet<>();
        if (ignoreCmd) {
            excluded.add(DataComponentTypes.CUSTOM_MODEL_DATA);
        }
        if (ignoreEnchants) {
            excluded.add(DataComponentTypes.ENCHANTMENTS);
            excluded.add(DataComponentTypes.STORED_ENCHANTMENTS);
        }
        if (ignoreName) {
            excluded.add(DataComponentTypes.CUSTOM_NAME);
        }
        if (ignoreLore) {
            excluded.add(DataComponentTypes.LORE);
        }
        return itemStack.matchesWithoutData(stack, excluded, true);
    }

    private int cmd() {
        return customModelData == null ? 0 : customModelData;
    }

    private Map<Enchantment, Integer> enchantMap() {
        return enchants == null ? Map.of() : enchants;
    }

    private String name() {
        return displayName == null ? "" : displayName;
    }

    private List<String> loreLines() {
        return lore == null ? List.of() : lore;
    }

    public List<ItemStack> createStacks(MmoItemsHook hook) {
        ItemStack base = createBase(hook);
        if (base == null) {
            return List.of(missing());
        }
        int max = Math.max(1, base.getMaxStackSize());
        int left = amount;
        List<ItemStack> stacks = new ArrayList<>();
        while (left > 0) {
            ItemStack part = base.clone();
            int give = Math.min(max, left);
            part.setAmount(give);
            stacks.add(part);
            left -= give;
        }
        return stacks;
    }

    public boolean resolvable(MmoItemsHook hook) {
        return createBase(hook) != null;
    }

    public ItemStack display(MmoItemsHook hook, boolean hideFlags) {
        ItemStack base = createBase(hook);
        if (base == null) {
            base = missing();
        } else {
            int shown = amount;
            int max = Math.max(1, base.getMaxStackSize());
            if (shown > max) {
                List<Component> lines = base.lore() == null ? new ArrayList<>() : new ArrayList<>(base.lore());
                lines.add(Text.component("&7x" + shown));
                base.lore(lines);
                shown = max;
            }
            base.setAmount(Math.max(1, shown));
        }
        if (hideFlags) {
            ItemMeta meta = base.getItemMeta();
            if (meta != null) {
                meta.addItemFlags(ItemFlag.values());
                base.setItemMeta(meta);
            }
        }
        return ItemTags.markTemplate(base, raw);
    }

    private ItemStack createBase(MmoItemsHook hook) {
        ItemStack created = switch (mode) {
            case MMO -> hook.create(type, id);
            case MMO_ID -> hook.createById(id);
            case VANILLA -> new ItemStack(material);
            case ITEM_STACK -> itemStack.clone();
            case INVALID -> null;
        };
        if (created == null) {
            return null;
        }
        if (mode != Mode.VANILLA && itemModel == null) {
            return created;
        }
        ItemMeta meta = created.getItemMeta();
        if (meta == null) {
            return created;
        }
        if (itemModel != null) {
            meta.setItemModel(itemModel);
        }
        if (customModelData != null) {
            meta.setCustomModelData(customModelData);
        }
        if (displayName != null) {
            meta.displayName(Text.component(displayName));
        }
        if (lore != null) {
            List<Component> lines = new ArrayList<>();
            for (String line : lore) {
                lines.add(Text.component(line));
            }
            meta.lore(lines);
        }
        created.setItemMeta(meta);
        if (enchants != null) {
            for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
                created.addUnsafeEnchantment(entry.getKey(), entry.getValue());
            }
        }
        return created;
    }

    private ItemStack missing() {
        ItemStack stack = new ItemStack(Material.BARRIER);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Text.component("&cไม่พบไอเทม"));
        if (raw != null && !raw.isBlank()) {
            String label = isItemStackSpec(raw.stripLeading()) ? "ข้อมูล ItemStack ไม่ถูกต้อง" : raw;
            meta.lore(List.of(Text.component("&7" + label)));
        }
        stack.setItemMeta(meta);
        return stack;
    }

    private static ItemSpec invalid(String raw) {
        return new ItemSpec(Mode.INVALID, raw == null ? "" : raw, null, null, null, 1, null, null, null, null, null, null);
    }

    private static Map<Enchantment, Integer> parseEnchants(String text) {
        Map<Enchantment, Integer> parsed = new LinkedHashMap<>();
        if (text == null || text.isBlank()) {
            return parsed;
        }
        for (String token : text.split(",")) {
            int split = token.lastIndexOf('=');
            if (split <= 0) {
                continue;
            }
            NamespacedKey key = NamespacedKey.fromString(token.substring(0, split).trim());
            if (key == null) {
                continue;
            }
            Enchantment enchantment = Registry.ENCHANTMENT.get(key);
            if (enchantment == null) {
                continue;
            }
            try {
                parsed.put(enchantment, Integer.parseInt(token.substring(split + 1).trim()));
            } catch (NumberFormatException ignored) {
                // ข้ามเลเวลที่อ่านไม่ได้
            }
        }
        return parsed;
    }

    private static Map<Enchantment, Integer> enchantsOf(ItemStack stack) {
        return new LinkedHashMap<>(stack.getEnchantments());
    }

    private static List<String> loreOf(ItemMeta meta) {
        if (meta == null || !meta.hasLore() || meta.lore() == null) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        for (Component line : meta.lore()) {
            lines.add(Text.legacy(line));
        }
        return lines;
    }

    private static List<String> split(String raw) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char character = raw.charAt(i);
            if (character == '\\' && i + 1 < raw.length()) {
                current.append(raw.charAt(++i));
                continue;
            }
            if (character == ';') {
                parts.add(current.toString().trim());
                current.setLength(0);
                continue;
            }
            current.append(character);
        }
        parts.add(current.toString().trim());
        return parts;
    }
}
