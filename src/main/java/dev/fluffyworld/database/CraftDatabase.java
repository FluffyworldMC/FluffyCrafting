package dev.fluffyworld.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import dev.fluffyworld.FluffyCrafting;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public final class CraftDatabase {

    private final FluffyCrafting plugin;
    private HikariDataSource source;
    private String table = "crafted";

    public CraftDatabase(FluffyCrafting plugin) {
        this.plugin = plugin;
    }

    public boolean open() {
        return source != null && !source.isClosed();
    }

    public void start() {
        close();
        FileConfiguration config = plugin.getConfig();
        String type = config.getString("database.type", "h2");
        boolean mysql = type != null && type.equalsIgnoreCase("mysql");
        HikariConfig pool = new HikariConfig();
        pool.setPoolName("FluffyCrafting");
        int maximum = Math.max(1, config.getInt("database.pool.maximum-pool-size", 10));
        int minimum = Math.min(maximum, Math.max(0, config.getInt("database.pool.minimum-idle", 2)));
        pool.setMaximumPoolSize(maximum);
        pool.setMinimumIdle(minimum);
        pool.setConnectionTimeout(Math.max(1000, config.getLong("database.pool.connection-timeout", 10000)));
        if (mysql) {
            table = mysqlTable(config.getString("database.mysql.table-prefix", "fluffycrafting_"));
            pool.setDriverClassName("com.mysql.cj.jdbc.Driver");
            pool.setJdbcUrl(mysqlUrl(config));
            pool.setUsername(config.getString("database.mysql.username", "root"));
            pool.setPassword(config.getString("database.mysql.password", ""));
        } else {
            table = "crafted";
            pool.setDriverClassName("org.h2.Driver");
            pool.setJdbcUrl(h2Url(config));
        }
        try {
            Class.forName(pool.getDriverClassName());
            source = new HikariDataSource(pool);
            createTable();
            plugin.getLogger().info("เชื่อมฐานข้อมูล " + (mysql ? "MySQL" : "H2") + " ตาราง " + table);
        } catch (ClassNotFoundException | SQLException | RuntimeException exception) {
            close();
            plugin.getLogger().log(Level.SEVERE, "เปิดฐานข้อมูลไม่สำเร็จ", exception);
        }
    }

    public void close() {
        if (source != null && !source.isClosed()) {
            source.close();
        }
        source = null;
    }

    public Set<String> load(UUID player) throws SQLException {
        Set<String> recipes = new HashSet<>();
        if (!open()) {
            throw new SQLException("ฐานข้อมูลยังไม่เปิด");
        }
        String sql = "SELECT recipe FROM `" + table + "` WHERE player_uuid = ?";
        try (Connection connection = source.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    recipes.add(result.getString("recipe"));
                }
            }
        }
        return recipes;
    }

    public void insert(UUID player, String recipe) throws SQLException {
        if (!open()) {
            throw new SQLException("ฐานข้อมูลยังไม่เปิด");
        }
        String sql = "INSERT INTO `" + table + "` (player_uuid, recipe) VALUES (?, ?)";
        try (Connection connection = source.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player.toString());
            statement.setString(2, recipe);
            statement.executeUpdate();
        }
    }

    private void createTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS `" + table + "` ("
                + "player_uuid CHAR(36) NOT NULL,"
                + "recipe VARCHAR(64) NOT NULL,"
                + "PRIMARY KEY (player_uuid, recipe)"
                + ")";
        try (Connection connection = source.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.execute();
        }
    }

    private String h2Url(FileConfiguration config) {
        String name = config.getString("database.h2.file", "database");
        if (name == null || name.isBlank() || name.contains("..") || name.contains("/") || name.contains("\\") || name.contains(":")) {
            name = "database";
        }
        if (name.endsWith(".mv.db")) {
            name = name.substring(0, name.length() - 6);
        }
        File file = new File(plugin.getDataFolder(), name);
        return "jdbc:h2:" + file.getAbsolutePath().replace('\\', '/') + ";MODE=MySQL";
    }

    private String mysqlUrl(FileConfiguration config) {
        String host = config.getString("database.mysql.host", "localhost");
        int port = config.getInt("database.mysql.port", 3306);
        String database = config.getString("database.mysql.database", "minecraft");
        boolean ssl = config.getBoolean("database.mysql.use-ssl", false);
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=" + ssl
                + "&allowPublicKeyRetrieval=true";
    }

    private String mysqlTable(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return "crafted";
        }
        if (!prefix.matches("[A-Za-z0-9_]*")) {
            plugin.getLogger().warning("table-prefix ใช้ได้แค่ตัวอักษร ตัวเลข และ _ จึงใช้ fluffycrafting_");
            prefix = "fluffycrafting_";
        }
        return prefix + "crafted";
    }
}
