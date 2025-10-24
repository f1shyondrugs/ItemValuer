package com.f1shy312.itemvaluer.database;

import com.f1shy312.itemvaluer.ItemValuer;
import com.f1shy312.itemvaluer.models.ItemData;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.Material;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class DatabaseManager {
    private final ItemValuer plugin;
    private HikariDataSource dataSource;
    private final Map<String, ItemData> itemCache = new HashMap<>();
    
    // Database configuration - loaded from config.yml
    
    public DatabaseManager(ItemValuer plugin) {
        this.plugin = plugin;
    }
    
    public boolean initialize() {
        try {
            setupDataSource();
            createTable();
            loadItemCache();
            
            // Check if table is empty and populate with vanilla items if needed
            CompletableFuture.runAsync(() -> {
                if (getItemCount() == 0 && plugin.getConfig().getBoolean("settings.auto-populate-vanilla", true)) {
                    plugin.getLogger().info("Database is empty. Populating with vanilla items...");
                    populateVanillaItems();
                    loadItemCache();
                }
            });
            
            return true;
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    private void setupDataSource() {
        HikariConfig config = new HikariConfig();
        
        String host = plugin.getConfig().getString("database.host", "localhost");
        int port = plugin.getConfig().getInt("database.port", 3306);
        String database = plugin.getConfig().getString("database.database", "ItemValuer");
        String username = plugin.getConfig().getString("database.username", "root");
        String password = plugin.getConfig().getString("database.password", "");
        
        config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=false&serverTimezone=UTC");
        config.setUsername(username);
        config.setPassword(password);
        
        // Connection pool settings from config
        config.setMaximumPoolSize(plugin.getConfig().getInt("connection-pool.maximum-pool-size", 10));
        config.setMinimumIdle(plugin.getConfig().getInt("connection-pool.minimum-idle", 2));
        config.setConnectionTimeout(plugin.getConfig().getLong("connection-pool.connection-timeout", 30000));
        config.setIdleTimeout(plugin.getConfig().getLong("connection-pool.idle-timeout", 600000));
        config.setMaxLifetime(plugin.getConfig().getLong("connection-pool.max-lifetime", 1800000));
        
        dataSource = new HikariDataSource(config);
    }
    
    private void createTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + getTableName() + " (" +
                    "material VARCHAR(255) NOT NULL," +
                    "value INT NOT NULL," +
                    "price DOUBLE NOT NULL," +
                    "rarity VARCHAR(20) NOT NULL," +
                    "custommodeldata INT NOT NULL DEFAULT 0," +
                    "PRIMARY KEY (material, custommodeldata)" +
                    ")";
        
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }
    
    private String getTableName() {
        return plugin.getConfig().getString("database.table", "items");
    }
    
    public void loadItemCache() {
        itemCache.clear();
        String sql = "SELECT * FROM " + getTableName();
        
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                String materialName = rs.getString("material");
                int value = rs.getInt("value");
                double price = rs.getDouble("price");
                String rarity = rs.getString("rarity");
                Integer customModelData = rs.getObject("custommodeldata", Integer.class);
                
                try {
                    Material material = Material.valueOf(materialName);
                    // Convert 0 back to null for the ItemData object
                    Integer actualCustomModelData = (customModelData != null && customModelData == 0) ? null : customModelData;
                    ItemData itemData = new ItemData(material, value, price, rarity, actualCustomModelData);
                    String key = generateCacheKey(material, actualCustomModelData);
                    itemCache.put(key, itemData);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid material in database: " + materialName);
                }
            }
            
            plugin.getLogger().info("Loaded " + itemCache.size() + " items into cache");
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load item cache: " + e.getMessage());
        }
    }
    
    public ItemData getItemData(Material material, Integer customModelData) {
        String key = generateCacheKey(material, customModelData);
        return itemCache.get(key);
    }
    
        public void updateItemData(Material material, Integer customModelData, String field, Object value) {
        CompletableFuture.runAsync(() -> {
            int cmdValue = customModelData == null ? 0 : customModelData;
            String sql = "UPDATE " + getTableName() + " SET " + field + " = ? WHERE material = ? AND custommodeldata = ?";
            
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                
                stmt.setObject(1, value);
                stmt.setString(2, material.name());
                stmt.setInt(3, cmdValue);
                
                stmt.executeUpdate();
                loadItemCache(); // Refresh cache
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to update item data: " + e.getMessage());
            }
        });
    }

    public void addItemData(Material material, Integer customModelData, int value, double price, String rarity) {
        CompletableFuture.runAsync(() -> {
            int cmdValue = customModelData == null ? 0 : customModelData;
            String sql = "INSERT INTO " + getTableName() + " (material, value, price, rarity, custommodeldata) VALUES (?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE value = VALUES(value), price = VALUES(price), rarity = VALUES(rarity)";
            
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                
                stmt.setString(1, material.name());
                stmt.setInt(2, value);
                stmt.setDouble(3, price);
                stmt.setString(4, rarity);
                stmt.setInt(5, cmdValue);
                
                stmt.executeUpdate();
                loadItemCache(); // Refresh cache
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to add item data: " + e.getMessage());
            }
        });
    }

    public int getItemCount() {
        String sql = "SELECT COUNT(*) FROM " + getTableName();
        
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to get item count: " + e.getMessage());
        }
        
        return 0;
    }

    public void resetToVanillaItems() {
        CompletableFuture.runAsync(() -> {
            try (Connection conn = dataSource.getConnection();
                 Statement stmt = conn.createStatement()) {
                
                stmt.execute("TRUNCATE TABLE " + getTableName());
                populateVanillaItems();
                loadItemCache();
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to reset database: " + e.getMessage());
            }
        });
    }

    private void populateVanillaItems() {
        String sql = "INSERT INTO " + getTableName() + " (material, value, price, rarity, custommodeldata) VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            for (Material material : Material.values()) {
                if (material.isItem() && !material.isLegacy()) {
                    // Generate balanced values based on material properties
                    int value = generateValue(material);
                    double price = generatePrice(material);
                    String rarity = generateRarity(material);
                    
                    stmt.setString(1, material.name());
                    stmt.setInt(2, value);
                    stmt.setDouble(3, price);
                    stmt.setString(4, rarity);
                    stmt.setInt(5, 0); // Use 0 for vanilla items (no custom model data)
                    stmt.addBatch();
                }
            }
            
            stmt.executeBatch();
            plugin.getLogger().info("Successfully populated database with vanilla items");
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to populate vanilla items: " + e.getMessage());
        }
    }
    
    private int generateValue(Material material) {
        // Generate values based on material rarity and usefulness
        String name = material.name();
        
        if (name.contains("DIAMOND")) return 1000 + (int)(Math.random() * 500);
        if (name.contains("NETHERITE")) return 2000 + (int)(Math.random() * 1000);
        if (name.contains("GOLD")) return 500 + (int)(Math.random() * 300);
        if (name.contains("IRON")) return 200 + (int)(Math.random() * 150);
        if (name.contains("EMERALD")) return 800 + (int)(Math.random() * 400);
        if (name.contains("ENCHANTED")) return 1500 + (int)(Math.random() * 800);
        
        return 10 + (int)(Math.random() * 90);
    }
    
    private double generatePrice(Material material) {
        // Generate prices based on value
        int value = generateValue(material);
        return Math.round((value * (0.8 + Math.random() * 0.4)) * 100.0) / 100.0;
    }
    
    private String generateRarity(Material material) {
        String name = material.name();
        
        if (name.contains("NETHERITE")) return "LEGENDARY";
        if (name.contains("DIAMOND")) return "EPIC";
        if (name.contains("EMERALD")) return "RARE";
        if (name.contains("GOLD")) return "UNCOMMON";
        if (name.contains("ENCHANTED")) return "EPIC";
        if (name.contains("TOTEM") || name.contains("ELYTRA") || name.contains("BEACON")) return "LEGENDARY";
        if (name.contains("NETHER_STAR") || name.contains("DRAGON")) return "MYTHIC";
        
        return "COMMON";
    }
    
    private String generateCacheKey(Material material, Integer customModelData) {
        return material.name() + "_" + (customModelData == null ? "0" : customModelData);
    }
    
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
} 