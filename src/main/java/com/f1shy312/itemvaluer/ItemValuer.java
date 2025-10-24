package com.f1shy312.itemvaluer;

import com.f1shy312.itemvaluer.commands.ItemDbCommand;
import com.f1shy312.itemvaluer.commands.SellCommand;
import com.f1shy312.itemvaluer.database.DatabaseManager;
import com.f1shy312.itemvaluer.listeners.EntityListener;
import com.f1shy312.itemvaluer.listeners.InventoryListener;
import com.f1shy312.itemvaluer.listeners.PlayerListener;
import com.f1shy312.itemvaluer.managers.ItemManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class ItemValuer extends JavaPlugin {
    
    private static ItemValuer instance;
    private DatabaseManager databaseManager;
    private ItemManager itemManager;
    private com.f1shy312.itemvaluer.listeners.LoreListener loreListener;
    
    @Override
    public void onEnable() {
        instance = this;
        
        // Save default config
        saveDefaultConfig();
        
        // Initialize database
        databaseManager = new DatabaseManager(this);
        if (!databaseManager.initialize()) {
            getLogger().severe("Failed to initialize database! Disabling plugin...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        
        // Initialize item manager
        itemManager = new ItemManager(this);
        
        // Register events based on display method
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        
        String displayMethod = getConfig().getString("settings.display-method", "hover").toLowerCase();
        switch (displayMethod) {
            case "lore":
                loreListener = new com.f1shy312.itemvaluer.listeners.LoreListener(this);
                getServer().getPluginManager().registerEvents(loreListener, this);
                getServer().getPluginManager().registerEvents(new EntityListener(this), this);
                getLogger().info("Using lore-based item display with periodic inventory scanning and ground item enrichment");
                break;
            case "chat":
                getServer().getPluginManager().registerEvents(new InventoryListener(this), this);
                getLogger().info("Using chat-based item display");
                break;
            case "actionbar":
                getServer().getPluginManager().registerEvents(new com.f1shy312.itemvaluer.listeners.ActionBarListener(this), this);
                getLogger().info("Using action bar item display");
                break;
            case "hover":
            default:
                getServer().getPluginManager().registerEvents(new com.f1shy312.itemvaluer.listeners.InventoryHoverListener(this), this);
                getLogger().info("Using inventory hover item display");
                break;
        }
        
        // Register commands
        getCommand("itemdb").setExecutor(new ItemDbCommand(this));
        
        SellCommand sellCommand = new SellCommand(this);
        getCommand("sell").setExecutor(sellCommand);
        getCommand("sell").setTabCompleter(sellCommand);
        getCommand("sellall").setExecutor(sellCommand);
        getCommand("sellall").setTabCompleter(sellCommand);
        
        getLogger().info("ItemValuer has been enabled!");
    }
    
    @Override
    public void onDisable() {
        if (loreListener != null) {
            loreListener.shutdown();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        getLogger().info("ItemValuer has been disabled!");
    }
    
    public static ItemValuer getInstance() {
        return instance;
    }
    
    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }
    
    public ItemManager getItemManager() {
        return itemManager;
    }
} 