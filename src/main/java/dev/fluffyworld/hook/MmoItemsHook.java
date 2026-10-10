package dev.fluffyworld.hook;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * อ่านและสร้างไอเทมผ่าน API ของ MMOItems:
 * {@code MMOItems.getTypeName}, {@code MMOItems.getID}, {@code MMOItems.plugin.getItem(type, id)}
 */
public final class MmoItemsHook {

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
    }

    public boolean enabled() {
        return enabled;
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
