package dev.fluffyworld.craft;

import dev.fluffyworld.config.YamlFiles;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public final class RecipeStore {

    private static final Pattern RECIPE_PATH = Pattern.compile("[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*");

    private final File folder;
    private final Logger logger;
    private final Object lock = new Object();
    private volatile Map<String, CraftRecipe> recipes = Map.of();

    public RecipeStore(File dataFolder, Logger logger) {
        this.folder = new File(dataFolder, "craftings");
        this.logger = logger;
    }

    public void load() {
        synchronized (lock) {
            loadLocked();
        }
    }

    public CraftRecipe get(String id) {
        if (id == null) {
            return null;
        }
        Map<String, CraftRecipe> snapshot = recipes;
        CraftRecipe direct = snapshot.get(id.toLowerCase(Locale.ROOT));
        if (direct != null) {
            return direct;
        }
        String path = recipeReference(id);
        String name = path.substring(path.lastIndexOf('/') + 1);
        CraftRecipe recipe = snapshot.get(name.toLowerCase(Locale.ROOT));
        return recipe != null && (!path.contains("/") || relativeId(recipe.file()).equalsIgnoreCase(path)) ? recipe : null;
    }

    public List<String> ids() {
        return recipes.values().stream().map(CraftRecipe::id).sorted().toList();
    }

    public List<String> commandIds() {
        var references = new LinkedHashSet<String>();
        for (CraftRecipe recipe : recipes.values()) {
            references.add(recipe.id());
            references.add(relativeId(recipe.file()));
        }
        return references.stream().sorted().toList();
    }

    public static boolean validCreatePath(String input) {
        return RECIPE_PATH.matcher(recipeReference(input)).matches();
    }

    private static String recipeReference(String input) {
        String path = input.replace('\\', '/');
        return path.toLowerCase(Locale.ROOT).endsWith(".yml") ? path.substring(0, path.length() - 4) : path;
    }

    private String relativeId(File file) {
        return recipeReference(folder.toPath().relativize(file.toPath()).toString());
    }

    public static boolean isEmpty(File folder) throws IOException {
        if (Files.notExists(folder.toPath())) {
            return true;
        }
        if (!folder.isDirectory()) {
            return false;
        }
        try (var entries = Files.find(folder.toPath().toRealPath(), Integer.MAX_VALUE,
                (path, attributes) -> attributes.isRegularFile())) {
            return entries.findAny().isEmpty();
        } catch (UncheckedIOException exception) {
            throw exception.getCause();
        }
    }

    public List<CraftRecipe> inCategory(String category) {
        List<CraftRecipe> found = new ArrayList<>();
        for (CraftRecipe recipe : recipes.values()) {
            if (recipe.category() != null && recipe.category().equalsIgnoreCase(category)) {
                found.add(recipe);
            }
        }
        found.sort(Comparator.comparingInt(CraftRecipe::priority).thenComparing(CraftRecipe::id));
        return found;
    }

    public boolean create(String name, String category, String itemRecipe) throws IOException {
        synchronized (lock) {
            if (!validCreatePath(name)) {
                throw new IOException("ชื่อหรือเส้นทางสูตรไม่ถูกต้อง");
            }
            String[] segments = recipeReference(name).split("/");
            String id = segments[segments.length - 1];
            if (get(id) != null) {
                return false;
            }
            Path parent = Files.createDirectories(folder.toPath());
            Path root = parent.toRealPath();
            if (recipeFiles().stream().anyMatch(file -> file.getName().equalsIgnoreCase(id + ".yml"))) {
                return false;
            }
            for (int i = 0; i < segments.length - 1; i++) {
                parent = parent.resolve(segments[i]);
                if (Files.notExists(parent, LinkOption.NOFOLLOW_LINKS)) {
                    Files.createDirectory(parent);
                }
                if (!Files.isDirectory(parent, LinkOption.NOFOLLOW_LINKS)
                        || !parent.toRealPath().equals(root.resolve(folder.toPath().relativize(parent)))) {
                    throw new IOException("โฟลเดอร์สูตรไม่ถูกต้อง: " + parent);
                }
            }
            File file = parent.resolve(id + ".yml").toFile();
            if (Files.exists(file.toPath(), LinkOption.NOFOLLOW_LINKS)) {
                return false;
            }
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.set("item_recipe", itemRecipe);
            yaml.set("conditions", List.of());
            yaml.set("priority", 1);
            yaml.set("category", category);
            yaml.set("actions_when_crafted", List.of());
            yaml.set("requires", List.of());
            RecipeSettings.defaults().write(yaml.createSection("settings"));
            yaml.save(file);
            loadLocked();
            return true;
        }
    }

    public boolean delete(String name) {
        synchronized (lock) {
            CraftRecipe recipe = get(name);
            if (recipe == null) {
                return false;
            }
            File file = recipe.file();
            try {
                if (Files.exists(file.toPath(), LinkOption.NOFOLLOW_LINKS)) {
                    requireRecipeFile(file);
                    Files.delete(file.toPath());
                }
            } catch (IOException exception) {
                logger.log(Level.WARNING, "ลบสูตร " + relativeId(file) + " ไม่สำเร็จ", exception);
                return false;
            }
            loadLocked();
            return true;
        }
    }

    public record Update(String result, List<String> requires, String category, Integer priority,
                         List<String> conditions, List<String> actions, RecipeSettings settings) {
    }

    public CraftRecipe update(CraftRecipe original, Update update) throws IOException {
        synchronized (lock) {
            File file = original.file();
            requireRecipeFile(file);
            YamlConfiguration yaml = YamlFiles.read(file);
            RecipeSettings.migrateLegacy(yaml);
            setChanged(yaml, "item_recipe", original.result(), update.result());
            setChanged(yaml, "requires", original.requires(), update.requires());
            setChanged(yaml, "conditions", original.conditions(), update.conditions());
            setChanged(yaml, "actions_when_crafted", original.actions(), update.actions());
            String previous = yaml.getString("category", "");
            if (!original.category().equals(update.category())) {
                yaml.set("category", update.category());
                if (update.priority() == null && !update.category().equalsIgnoreCase(previous)) {
                    yaml.set("priority", update.category().isBlank() ? 1 : nextPriority(update.category(), file));
                }
            }
            if (update.priority() != null) {
                yaml.set("priority", update.priority());
            }
            update.settings().writeChanges(yaml, original.settings());

            YamlFiles.replace(file, yaml);
            loadLocked();
            CraftRecipe saved = recipes.get(original.id().toLowerCase(Locale.ROOT));
            if (saved == null || !saved.file().equals(file)) {
                throw new IOException("โหลดสูตรหลังบันทึกไม่ได้: " + file.getName());
            }
            return saved;
        }
    }

    private static void setChanged(YamlConfiguration yaml, String key, Object original, Object updated) {
        if (!original.equals(updated)) {
            yaml.set(key, updated);
        }
    }

    private void requireRecipeFile(File file) throws IOException {
        Path path = file.toPath();
        Path expected = folder.toPath().toRealPath().resolve(folder.toPath().relativize(path));
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || !path.toRealPath().equals(expected)) {
            throw new IOException("ตำแหน่งไฟล์สูตรไม่ถูกต้อง: " + file);
        }
    }

    private int nextPriority(String category, File self) {
        int highest = 0;
        String selfPath = self.getAbsolutePath();
        for (CraftRecipe recipe : recipes.values()) {
            if (recipe.file().getAbsolutePath().equals(selfPath)) {
                continue;
            }
            if (recipe.category() != null && recipe.category().equalsIgnoreCase(category)) {
                highest = Math.max(highest, recipe.priority());
            }
        }
        return highest == Integer.MAX_VALUE ? highest : highest + 1;
    }

    private void loadLocked() {
        if (!folder.exists() && !folder.mkdirs()) {
            logger.warning("สร้างโฟลเดอร์สูตรไม่สำเร็จ");
        }
        Map<String, CraftRecipe> loaded = new LinkedHashMap<>();
        List<File> files = recipeFiles();
        for (File file : files) {
            String path = relativeId(file);
            try {
                YamlConfiguration yaml = YamlFiles.read(file);
                try {
                    if (RecipeSettings.migrateLegacy(yaml)) {
                        YamlFiles.replace(file, yaml);
                    }
                } catch (IOException exception) {
                    logger.log(Level.WARNING, "แปลง settings ใน " + path + " ไม่สำเร็จ", exception);
                }
                CraftRecipe recipe = CraftRecipe.load(file, yaml);
                if (recipe.result().isBlank()) {
                    logger.warning("สูตร " + path + " ไม่มี item_recipe");
                    continue;
                }
                CraftRecipe existing = loaded.putIfAbsent(recipe.id().toLowerCase(Locale.ROOT), recipe);
                if (existing != null) {
                    logger.warning("ชื่อสูตรซ้ำ: " + path + " ใช้ชื่อเดียวกับ " + relativeId(existing.file()));
                }
            } catch (IOException | RuntimeException exception) {
                logger.log(Level.WARNING, "โหลดสูตร " + path + " ไม่ได้", exception);
            }
        }
        recipes = Map.copyOf(loaded);
    }

    private List<File> recipeFiles() {
        List<File> files = new ArrayList<>();
        try {
            Path root = folder.toPath().toRealPath();
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) throws IOException {
                    return directory.toRealPath().equals(directory) ? FileVisitResult.CONTINUE : FileVisitResult.SKIP_SUBTREE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    if (attributes.isRegularFile() && file.getFileName().toString().endsWith(".yml")) {
                        files.add(folder.toPath().resolve(root.relativize(file)).toFile());
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exception) {
                    logger.log(Level.WARNING, "อ่านเส้นทางสูตร " + file + " ไม่สำเร็จ", exception);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException exception) {
            logger.log(Level.WARNING, "อ่านโฟลเดอร์สูตรไม่สำเร็จ", exception);
        }
        files.sort(Comparator.comparingInt((File file) -> folder.toPath().relativize(file.toPath()).getNameCount())
                .thenComparing(this::relativeId));
        return files;
    }
}
