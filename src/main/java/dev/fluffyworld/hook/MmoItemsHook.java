package dev.fluffyworld.hook;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * อ่านและสร้างไอเทมผ่าน API ของ MMOItems:
 * {@code MMOItems.getTypeName}, {@code MMOItems.getID}, {@code MMOItems.plugin.getItem(type, id)}
 */
public final class MmoItemsHook {

    public record Soulbound(UUID owner, String name, int level) {
    }

    private final Logger logger;
    private final boolean enabled;
    private final Method getTypeName;
    private final Method getId;
    private final Object pluginInstance;
    private final Method getItem;
    private final Object types;
    private final Method getAllTypes;
    private final Method typeGetId;
    private final Object templates;
    private final Method getTemplateNames;
    private final boolean soulbound;
    private final Constructor<?> liveItem;
    private final Method hasData;
    private final Method getData;
    private final Method setData;
    private final Method newBuilder;
    private final Method build;
    private final Object soulboundStat;
    private final Constructor<?> soulboundData;
    private final Method soulboundUuid;
    private final Method soulboundName;
    private final Method soulboundLevel;

    public MmoItemsHook(Logger logger) {
        this.logger = logger;
        Plugin plugin = Bukkit.getPluginManager().getPlugin("MMOItems");
        if (plugin == null || !plugin.isEnabled()) {
            this.enabled = false;
            this.getTypeName = null;
            this.getId = null;
            this.pluginInstance = null;
            this.getItem = null;
            this.types = null;
            this.getAllTypes = null;
            this.typeGetId = null;
            this.templates = null;
            this.getTemplateNames = null;
            this.soulbound = false;
            this.liveItem = null;
            this.hasData = null;
            this.getData = null;
            this.setData = null;
            this.newBuilder = null;
            this.build = null;
            this.soulboundStat = null;
            this.soulboundData = null;
            this.soulboundUuid = null;
            this.soulboundName = null;
            this.soulboundLevel = null;
            return;
        }
        Method typeName = null;
        Method id = null;
        Object instance = null;
        Method item = null;
        Object typeManager = null;
        Method allTypes = null;
        Method typeId = null;
        Object templateManager = null;
        Method templateNames = null;
        boolean ready = false;
        Constructor<?> liveItemCtor = null;
        Method hasDataMethod = null;
        Method getDataMethod = null;
        Method setDataMethod = null;
        Method newBuilderMethod = null;
        Method buildMethod = null;
        Object soulboundStatField = null;
        Constructor<?> soulboundDataCtor = null;
        Method soulboundUuidMethod = null;
        Method soulboundNameMethod = null;
        Method soulboundLevelMethod = null;
        boolean soulboundReady = false;
        try {
            ClassLoader loader = plugin.getClass().getClassLoader();
            Class<?> api = Class.forName("net.Indyuce.mmoitems.MMOItems", true, loader);
            Class<?> typeClass = Class.forName("net.Indyuce.mmoitems.api.Type", true, loader);
            typeName = api.getMethod("getTypeName", ItemStack.class);
            id = api.getMethod("getID", ItemStack.class);
            instance = api.getField("plugin").get(null);
            item = instance.getClass().getMethod("getItem", String.class, String.class);
            typeManager = instance.getClass().getMethod("getTypes").invoke(instance);
            allTypes = typeManager.getClass().getMethod("getAll");
            typeId = typeClass.getMethod("getId");
            templateManager = instance.getClass().getMethod("getTemplates").invoke(instance);
            templateNames = templateManager.getClass().getMethod("getTemplateNames", typeClass);
            ready = true;
        } catch (ReflectiveOperationException exception) {
            logger.log(Level.WARNING, "เชื่อม MMOItems ไม่สำเร็จ", exception);
        }
        if (ready) {
            try {
                ClassLoader loader = plugin.getClass().getClassLoader();
                Class<?> liveClass = Class.forName("net.Indyuce.mmoitems.api.item.mmoitem.LiveMMOItem", true, loader);
                Class<?> itemClass = Class.forName("net.Indyuce.mmoitems.api.item.mmoitem.MMOItem", true, loader);
                Class<?> statClass = Class.forName("net.Indyuce.mmoitems.stat.type.ItemStat", true, loader);
                Class<?> dataClass = Class.forName("net.Indyuce.mmoitems.stat.data.type.StatData", true, loader);
                Class<?> soulboundDataClass = Class.forName("net.Indyuce.mmoitems.stat.data.SoulboundData", true, loader);
                Class<?> builderClass = Class.forName("net.Indyuce.mmoitems.api.item.build.ItemStackBuilder", true, loader);
                Class<?> statsClass = Class.forName("net.Indyuce.mmoitems.ItemStats", true, loader);
                liveItemCtor = liveClass.getConstructor(ItemStack.class);
                hasDataMethod = itemClass.getMethod("hasData", statClass);
                getDataMethod = itemClass.getMethod("getData", statClass);
                setDataMethod = itemClass.getMethod("setData", statClass, dataClass);
                newBuilderMethod = itemClass.getMethod("newBuilder");
                try {
                    buildMethod = builderClass.getMethod("buildSilently");
                } catch (NoSuchMethodException exception) {
                    buildMethod = builderClass.getMethod("build");
                }
                soulboundStatField = statsClass.getField("SOULBOUND").get(null);
                soulboundDataCtor = soulboundDataClass.getConstructor(UUID.class, String.class, int.class);
                soulboundUuidMethod = soulboundDataClass.getMethod("getUniqueId");
                soulboundNameMethod = soulboundDataClass.getMethod("getName");
                soulboundLevelMethod = soulboundDataClass.getMethod("getLevel");
                soulboundReady = true;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
                logger.log(Level.WARNING, "เชื่อมระบบ soulbound ของ MMOItems ไม่สำเร็จ", exception);
            }
        }
        this.enabled = ready;
        this.getTypeName = typeName;
        this.getId = id;
        this.pluginInstance = instance;
        this.getItem = item;
        this.types = typeManager;
        this.getAllTypes = allTypes;
        this.typeGetId = typeId;
        this.templates = templateManager;
        this.getTemplateNames = templateNames;
        this.soulbound = soulboundReady;
        this.liveItem = liveItemCtor;
        this.hasData = hasDataMethod;
        this.getData = getDataMethod;
        this.setData = setDataMethod;
        this.newBuilder = newBuilderMethod;
        this.build = buildMethod;
        this.soulboundStat = soulboundStatField;
        this.soulboundData = soulboundDataCtor;
        this.soulboundUuid = soulboundUuidMethod;
        this.soulboundName = soulboundNameMethod;
        this.soulboundLevel = soulboundLevelMethod;
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean soulboundEnabled() {
        return soulbound;
    }

    public Soulbound owner(ItemStack stack) {
        if (!soulbound || stack == null || stack.getType().isAir() || read(stack) == null) {
            return null;
        }
        try {
            Object item = liveItem.newInstance(stack);
            if (!(Boolean) hasData.invoke(item, soulboundStat)) {
                return null;
            }
            Object data = getData.invoke(item, soulboundStat);
            if (data == null) {
                return null;
            }
            UUID uuid = (UUID) soulboundUuid.invoke(data);
            if (uuid == null) {
                return null;
            }
            String name = (String) soulboundName.invoke(data);
            int level = (Integer) soulboundLevel.invoke(data);
            return new Soulbound(uuid, name, level);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            logger.log(Level.WARNING, "อ่าน soulbound ของไอเทม MMOItems ไม่ได้", exception);
            return null;
        }
    }

    public ItemStack bind(ItemStack stack, Soulbound owner) {
        if (stack == null || stack.getType().isAir() || owner == null || owner.owner() == null) {
            return stack;
        }
        if (!soulbound || read(stack) == null) {
            return stack;
        }
        try {
            Object item = liveItem.newInstance(stack);
            Object data = soulboundData.newInstance(
                    owner.owner(),
                    owner.name() == null ? "" : owner.name(),
                    Math.max(1, owner.level())
            );
            setData.invoke(item, soulboundStat, data);
            Object builder = newBuilder.invoke(item);
            ItemStack built = (ItemStack) build.invoke(builder);
            if (built == null || built.getType().isAir() || built.getItemMeta() == null) {
                return null;
            }
            ItemStack copy = stack.clone();
            copy.setItemMeta(built.getItemMeta());
            return copy;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            logger.log(Level.WARNING, "ใส่ soulbound ให้ไอเทมผล MMOItems ไม่ได้", exception);
            return null;
        }
    }

    public String[] read(ItemStack stack) {
        if (!enabled || stack == null || stack.getType().isAir()) {
            return null;
        }
        try {
            String type = (String) getTypeName.invoke(null, stack);
            String id = (String) getId.invoke(null, stack);
            if (type == null || id == null || type.isBlank() || id.isBlank()) {
                return null;
            }
            return new String[]{type, id};
        } catch (ReflectiveOperationException exception) {
            logger.log(Level.WARNING, "อ่านไอเทม MMOItems ไม่ได้", exception);
            return null;
        }
    }

    public ItemStack create(String type, String id) {
        if (!enabled || type == null || id == null) {
            return null;
        }
        try {
            Object created = getItem.invoke(pluginInstance, type, id);
            if (created instanceof ItemStack stack && !stack.getType().isAir()) {
                return stack.clone();
            }
        } catch (ReflectiveOperationException exception) {
            logger.log(Level.WARNING, "สร้างไอเทม MMOItems " + type + ":" + id + " ไม่ได้", exception);
        }
        return null;
    }

    public ItemStack createById(String id) {
        String[] found = find(id);
        if (found == null) {
            return null;
        }
        return create(found[0], found[1]);
    }

    public String[] find(String id) {
        if (!enabled || id == null || id.isBlank()) {
            return null;
        }
        try {
            Object all = getAllTypes.invoke(types);
            if (!(all instanceof Collection<?> collection)) {
                return null;
            }
            String[] ignoreCase = null;
            for (Object type : collection) {
                String typeId = (String) typeGetId.invoke(type);
                Object names = getTemplateNames.invoke(templates, type);
                if (!(names instanceof List<?> list)) {
                    continue;
                }
                for (Object name : list) {
                    String templateId = String.valueOf(name);
                    if (templateId.equals(id)) {
                        return new String[]{typeId, templateId};
                    }
                    if (ignoreCase == null && templateId.equalsIgnoreCase(id)) {
                        ignoreCase = new String[]{typeId, templateId};
                    }
                }
            }
            return ignoreCase;
        } catch (ReflectiveOperationException exception) {
            logger.log(Level.WARNING, "ค้นไอเทม MMOItems " + id + " ไม่ได้", exception);
            return null;
        }
    }
}
