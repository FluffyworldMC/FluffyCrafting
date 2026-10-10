package dev.fluffyworld.util;

import com.github.Anon8281.universalScheduler.scheduling.schedulers.TaskScheduler;
import dev.fluffyworld.FluffyCrafting;
import org.bukkit.entity.Player;

public final class Tasks {

    private Tasks() {
    }

    public static void runPlayer(Player player, Runnable runnable) {
        TaskScheduler scheduler = FluffyCrafting.getScheduler();
        if (scheduler.isEntityThread(player)) {
            runnable.run();
            return;
        }
        scheduler.runTask(player, runnable);
    }

    public static void runGlobal(Runnable runnable) {
        FluffyCrafting.getScheduler().runTask(runnable);
    }

    public static void runAsync(Runnable runnable) {
        FluffyCrafting.getScheduler().runTaskAsynchronously(runnable);
    }
}
