package dev.fluffyworld;

import com.github.Anon8281.universalScheduler.UniversalScheduler;
import com.github.Anon8281.universalScheduler.scheduling.schedulers.TaskScheduler;
import dev.fluffyworld.command.CraftCommand;
import dev.fluffyworld.config.PluginFiles;
import dev.fluffyworld.database.CraftDatabase;
import dev.fluffyworld.database.CraftedOnce;
import dev.fluffyworld.database.DatabaseListener;
import dev.fluffyworld.craft.CraftActions;
import dev.fluffyworld.craft.Crafter;
import dev.fluffyworld.craft.RecipeStore;
import dev.fluffyworld.hook.MmoItemsHook;
import dev.fluffyworld.hook.PlaceholderHook;
import dev.fluffyworld.menu.MenuListener;
import dev.fluffyworld.menu.Menus;
import dev.fluffyworld.sound.CraftSounds;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.logging.Level;

public final class FluffyCrafting extends JavaPlugin {

    private static FluffyCrafting instance;
    private static TaskScheduler scheduler;
    private MmoItemsHook mmoItems;
    private PlaceholderHook placeholders;
    private final Object filesLock = new Object();
    private volatile PluginFiles files;
    private RecipeStore recipes;
    private Menus menus;
    private Crafter crafter;
    private CraftActions actions;
    private CraftSounds sounds;
    private CraftDatabase database;
    private CraftedOnce crafted;

    @Override
    public void onEnable() {
        instance = this;
        scheduler = UniversalScheduler.getScheduler(this);
        saveDefaultConfig();
        database = new CraftDatabase(this);
        database.start();
        crafted = new CraftedOnce(this, database);
        mmoItems = new MmoItemsHook(getLogger());
        placeholders = new PlaceholderHook(getLogger());
        recipes = new RecipeStore(getDataFolder(), getLogger());
        crafter = new Crafter(this);
        actions = new CraftActions(this);
        sounds = new CraftSounds(this);
        menus = new Menus(this);
        try {
            files = PluginFiles.load(this);
            recipes.load();
        } catch (RuntimeException exception) {
            getLogger().log(Level.SEVERE, "โหลด FluffyCrafting ไม่สำเร็จ", exception);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (getServer().getPluginManager().isPluginEnabled("DialogEngine")) {
            menus.enableStudio();
        }
        CraftCommand command = new CraftCommand(this);
        PluginCommand pluginCommand = getCommand("fcraft");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new DatabaseListener(this), this);
        for (Player player : getServer().getOnlinePlayers()) {
            crafted.request(player);
        }
        getLogger().info("โหลดสูตร " + recipes.ids().size() + " ไฟล์");
    }

    @Override
    public void onDisable() {
        if (database != null) {
            database.close();
        }
        if (scheduler != null) {
            scheduler.cancelTasks();
            scheduler = null;
        }
        instance = null;
    }

    public void reloadFiles() {
        reloadConfig();
        synchronized (filesLock) {
            files = PluginFiles.load(this);
        }
        recipes.load();
        if (database != null) {
            database.start();
        }
        if (crafted != null) {
            crafted.reset();
            for (Player player : getServer().getOnlinePlayers()) {
                crafted.request(player);
            }
        }
    }

    public CraftedOnce crafted() {
        return crafted;
    }

    public static FluffyCrafting getInstance() {
        return instance;
    }

    public static @NotNull TaskScheduler getScheduler() {
        return scheduler;
    }

    public MmoItemsHook mmoItems() {
        return mmoItems;
    }

    public PlaceholderHook placeholders() {
        return placeholders;
    }

    public PluginFiles files() {
        return files;
    }

    public boolean createCategory(String id, Map<String, Object> item) throws IOException {
        synchronized (filesLock) {
            PluginFiles updated = files.createCategory(new File(getDataFolder(), "categories.yml"), id, item);
            if (updated == null) {
                return false;
            }
            files = updated;
            return true;
        }
    }

    public RecipeStore recipes() {
        return recipes;
    }

    public Menus menus() {
        return menus;
    }

    public Crafter crafter() {
        return crafter;
    }

    public CraftActions actions() {
        return actions;
    }

    public CraftSounds sounds() {
        return sounds;
    }
}
