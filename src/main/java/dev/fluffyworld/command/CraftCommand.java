package dev.fluffyworld.command;

import dev.fluffyworld.FluffyCrafting;
import dev.fluffyworld.config.PluginFiles;
import dev.fluffyworld.craft.CraftRecipe;
import dev.fluffyworld.craft.RecipeStore;
import dev.fluffyworld.item.ItemBuilder;
import dev.fluffyworld.item.ItemSpec;
import dev.fluffyworld.util.Tasks;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

public final class CraftCommand implements TabExecutor {

    private static final String NAME = "[A-Za-z0-9_-]+";
    private static final String CATEGORY_CREATE = "fluffycrafting.category.create";

    private final FluffyCrafting plugin;

    public CraftCommand(FluffyCrafting plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                plugin.files().messages().send(sender, "usage");
                return true;
            }
            if (!player.hasPermission("fluffycrafting.use")) {
                plugin.files().messages().send(player, "no-permission");
                return true;
            }
            Tasks.runPlayer(player, () -> plugin.menus().openMain(player));
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "open" -> open(sender, args);
            case "create" -> create(sender, args);
            case "category" -> category(sender, args);
            case "edit" -> edit(sender, args);
            case "delete" -> delete(sender, args);
            case "reload" -> reload(sender);
            default -> plugin.files().messages().send(sender, "usage");
        }
        return true;
    }

    private void open(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.files().messages().send(sender, "usage");
            return;
        }
        String mode = args[1].toLowerCase(Locale.ROOT);
        if (!mode.equals("category") && !mode.equals("craft")) {
            plugin.files().messages().send(sender, "usage");
            return;
        }
        Player target = target(sender, args, 3);
        if (target == null) {
            return;
        }
        String name = args[2];
        if (mode.equals("category") && name.toLowerCase(Locale.ROOT).endsWith(".yml")) {
            name = name.substring(0, name.length() - 4);
        }
        Player opening = target;
        if (mode.equals("category")) {
            String category = plugin.files().resolveCategory(name);
            if (category == null) {
                plugin.files().messages().send(sender, "category-not-found", "category", args[2]);
                return;
            }
            Tasks.runPlayer(opening, () -> {
                if (opening.isOnline()) {
                    plugin.menus().openCategory(opening, category);
                }
            });
            return;
        }
        CraftRecipe recipe = plugin.recipes().get(name);
        if (recipe == null) {
            plugin.files().messages().send(sender, "recipe-not-found", "recipe", name);
            return;
        }
        Tasks.runPlayer(opening, () -> {
            if (opening.isOnline()) {
                plugin.menus().openCraftFile(opening, recipe);
            }
        });
    }

    private Player target(CommandSender sender, String[] args, int index) {
        if (args.length > index) {
            Player target = Bukkit.getPlayerExact(args[index]);
            if (target == null) {
                plugin.files().messages().send(sender, "player-not-found", "player", args[index]);
                return null;
            }
            boolean self = sender instanceof Player player && player.getUniqueId().equals(target.getUniqueId());
            if (!self && !sender.hasPermission("fluffycrafting.open.other")) {
                plugin.files().messages().send(sender, "no-permission");
                return null;
            }
            if (self && !sender.hasPermission("fluffycrafting.use")) {
                plugin.files().messages().send(sender, "no-permission");
                return null;
            }
            return target;
        }
        if (sender instanceof Player player) {
            if (!player.hasPermission("fluffycrafting.use")) {
                plugin.files().messages().send(player, "no-permission");
                return null;
            }
            return player;
        }
        plugin.files().messages().send(sender, "usage");
        return null;
    }

    private void create(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.files().messages().send(sender, "players-only");
            return;
        }
        if (!player.hasPermission("fluffycrafting.create")) {
            plugin.files().messages().send(player, "no-permission");
            return;
        }
        if (args.length < 2 || !RecipeStore.validCreatePath(args[1])) {
            plugin.files().messages().send(player, args.length < 2 ? "usage" : "invalid-recipe-path");
            return;
        }
        String name = args[1];
        Tasks.runPlayer(player, () -> {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType().isAir() || hand.getAmount() <= 0) {
                plugin.files().messages().send(player, "hold-item");
                return;
            }
            ItemStack one = hand.clone();
            one.setAmount(1);
            String encoded = ItemSpec.write(one, plugin.mmoItems());
            Tasks.runAsync(() -> {
                try {
                    boolean created = plugin.recipes().create(name, "", encoded);
                    Tasks.runPlayer(player, () -> {
                        if (!player.isOnline()) {
                            return;
                        }
                        if (created) {
                            plugin.files().messages().send(player, "created", "name", name);
                        } else {
                            plugin.files().messages().send(player, "file-exists", "name", name);
                        }
                    });
                } catch (IOException exception) {
                    plugin.getLogger().log(Level.WARNING, "สร้างสูตร " + name + " ไม่สำเร็จ", exception);
                    Tasks.runPlayer(player, () -> {
                        if (player.isOnline()) {
                            plugin.files().messages().send(player, "edit-fail");
                        }
                    });
                }
            });
        });
    }

    private void category(CommandSender sender, String[] args) {
        if (!sender.hasPermission(CATEGORY_CREATE)) {
            plugin.files().messages().send(sender, "no-permission");
            return;
        }
        if (args.length < 4 || !args[1].equalsIgnoreCase("create")) {
            plugin.files().messages().send(sender, "category-create-syntax");
            return;
        }
        String displayName = categoryDisplayName(args);
        if (displayName.isBlank()) {
            plugin.files().messages().send(sender, "category-create-syntax");
            return;
        }
        if (!(sender instanceof Player player)) {
            plugin.files().messages().send(sender, "players-only");
            return;
        }
        String id = args[2];
        if (!id.matches(NAME)) {
            plugin.files().messages().send(player, "invalid-name");
            return;
        }
        Tasks.runPlayer(player, () -> {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType().isAir() || hand.getAmount() <= 0) {
                plugin.files().messages().send(player, "hold-item");
                return;
            }
            var icon = ItemBuilder.describeIcon(hand, displayName);
            Tasks.runAsync(() -> {
                String message;
                try {
                    message = plugin.createCategory(id, icon) ? "category-created" : "category-exists";
                } catch (IOException | RuntimeException exception) {
                    plugin.getLogger().log(Level.WARNING, "สร้างหมวด " + id + " ไม่สำเร็จ", exception);
                    message = "category-create-fail";
                }
                String outcome = message;
                Tasks.runPlayer(player, () -> {
                    if (player.isOnline()) {
                        plugin.files().messages().send(player, outcome, "category", id);
                    }
                });
            });
        });
    }

    private static String categoryDisplayName(String[] args) {
        String name = String.join(" ", Arrays.copyOfRange(args, 3, args.length)).strip();
        if (name.length() >= 2 && name.startsWith("\"") && name.endsWith("\"")) {
            return name.substring(1, name.length() - 1).strip();
        }
        return name;
    }

    private void edit(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.files().messages().send(sender, "players-only");
            return;
        }
        if (!player.hasPermission("fluffycrafting.edit")) {
            plugin.files().messages().send(player, "no-permission");
            return;
        }
        if (args.length < 2) {
            plugin.files().messages().send(player, "usage");
            return;
        }
        String name = args[1];
        CraftRecipe recipe = plugin.recipes().get(name);
        if (recipe == null) {
            plugin.files().messages().send(player, "recipe-not-found", "recipe", name);
            return;
        }
        Tasks.runPlayer(player, () -> {
            if (player.isOnline()) {
                plugin.menus().openEdit(player, recipe);
            }
        });
    }

    private void delete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("fluffycrafting.delete")) {
            plugin.files().messages().send(sender, "no-permission");
            return;
        }
        if (args.length < 2) {
            plugin.files().messages().send(sender, "usage");
            return;
        }
        String name = args[1];
        if (plugin.recipes().delete(name)) {
            plugin.files().messages().send(sender, "deleted", "name", name);
        } else {
            plugin.files().messages().send(sender, "recipe-not-found", "recipe", name);
        }
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission("fluffycrafting.reload")) {
            plugin.files().messages().send(sender, "no-permission");
            return;
        }
        plugin.reloadFiles();
        plugin.files().messages().send(sender, "reloaded");
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> commands = new ArrayList<>(List.of("open", "create", "edit", "delete", "reload"));
            if (sender instanceof Player && sender.hasPermission(CATEGORY_CREATE)) {
                commands.add("category");
            }
            return filter(commands, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("category")) {
            return sender instanceof Player && sender.hasPermission(CATEGORY_CREATE)
                    ? filter(List.of("create"), args[1]) : List.of();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("open")) {
            return filter(List.of("category", "craft"), args[1]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("edit") || args[0].equalsIgnoreCase("delete"))) {
            return filter(plugin.recipes().commandIds(), args[1].replace('\\', '/'));
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("create")) {
            return List.of();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("open") && args[1].equalsIgnoreCase("category")) {
            return filter(categoryIds(), args[2]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("open") && args[1].equalsIgnoreCase("craft")) {
            return filter(plugin.recipes().commandIds(), args[2].replace('\\', '/'));
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("open")) {
            return filter(playerNames(), args[3]);
        }
        return List.of();
    }

    private List<String> categoryIds() {
        List<String> ids = new ArrayList<>();
        for (PluginFiles.CategoryIcon icon : plugin.files().categories()) {
            ids.add(icon.id());
        }
        return ids;
    }

    private static List<String> playerNames() {
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            names.add(player.getName());
        }
        return names;
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> matched = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) {
                matched.add(option);
            }
        }
        return matched;
    }
}
