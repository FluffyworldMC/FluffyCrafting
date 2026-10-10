package dev.fluffyworld.database;

import dev.fluffyworld.FluffyCrafting;
import dev.fluffyworld.util.Tasks;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class CraftedOnce {

    private final FluffyCrafting plugin;
    private final CraftDatabase database;
    private final ConcurrentHashMap<UUID, Set<String>> cache = new ConcurrentHashMap<>();
    private final Set<UUID> loading = ConcurrentHashMap.newKeySet();
    private final Set<UUID> ready = ConcurrentHashMap.newKeySet();

    public CraftedOnce(FluffyCrafting plugin, CraftDatabase database) {
        this.plugin = plugin;
        this.database = database;
    }

    public void reset() {
        cache.clear();
        loading.clear();
        ready.clear();
    }

    public void request(Player player) {
        UUID id = player.getUniqueId();
        if (!database.open() || ready.contains(id) || !loading.add(id)) {
            return;
        }
        Tasks.runAsync(() -> {
            try {
                Set<String> recipes = ConcurrentHashMap.newKeySet();
                recipes.addAll(database.load(id));
                if (player.isOnline()) {
                    cache.put(id, recipes);
                    ready.add(id);
                }
            } catch (SQLException exception) {
                plugin.getLogger().log(Level.WARNING, "โหลดประวัติคราฟต์ของ " + player.getName() + " ไม่สำเร็จ", exception);
            } finally {
                loading.remove(id);
            }
        });
    }

    public void forget(UUID player) {
        cache.remove(player);
        ready.remove(player);
        loading.remove(player);
    }

    public boolean ready(Player player) {
        return database.open() && ready.contains(player.getUniqueId());
    }

    public boolean has(Player player, String recipeId) {
        Set<String> recipes = cache.get(player.getUniqueId());
        if (recipes == null || recipeId == null) {
            return false;
        }
        for (String id : recipes) {
            if (id.equalsIgnoreCase(recipeId)) {
                return true;
            }
        }
        return false;
    }

    public void mark(Player player, String recipeId) {
        if (recipeId == null || recipeId.isBlank() || !ready(player)) {
            return;
        }
        Set<String> recipes = cache.get(player.getUniqueId());
        if (recipes == null || !recipes.add(recipeId)) {
            return;
        }
        UUID id = player.getUniqueId();
        Tasks.runAsync(() -> {
            try {
                database.insert(id, recipeId);
            } catch (SQLException exception) {
                recipes.remove(recipeId);
                plugin.getLogger().log(Level.WARNING, "บันทึกคราฟต์ครั้งเดียวของ " + player.getName() + " ไม่สำเร็จ", exception);
            }
        });
    }
}
