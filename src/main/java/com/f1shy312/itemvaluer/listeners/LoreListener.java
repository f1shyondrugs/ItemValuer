package com.f1shy312.itemvaluer.listeners;

import com.f1shy312.itemvaluer.ItemValuer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class LoreListener implements Listener {
    private final ItemValuer plugin;
    private BukkitTask inventoryScanner;
    
    public LoreListener(ItemValuer plugin) {
        this.plugin = plugin;
        startInventoryScanner();
    }
    
    // Start a periodic task to scan all player inventories
    private void startInventoryScanner() {
        inventoryScanner = new BukkitRunnable() {
            @Override
            public void run() {
                // Scan all online players' inventories every 2 seconds
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    scanAndEnrichInventory(player);
                }
            }
        }.runTaskTimer(plugin, 40L, 40L); // Start after 2 seconds, repeat every 2 seconds
    }
    
    // Scan and enrich a player's entire inventory
    private void scanAndEnrichInventory(Player player) {
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && !plugin.getItemManager().hasItemValuerLore(item)) {
                ItemStack enrichedItem = plugin.getItemManager().enrichItem(item);
                if (enrichedItem != null) {
                    player.getInventory().setItem(i, enrichedItem);
                }
            }
        }
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Delay to ensure player is fully loaded
        new BukkitRunnable() {
            @Override
            public void run() {
                plugin.getItemManager().enrichPlayerInventory(player);
            }
        }.runTaskLater(plugin, 20L);
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getEntity();
        ItemStack item = event.getItem().getItemStack();
        
        // Delay enrichment to ensure the item is in the inventory
        new BukkitRunnable() {
            @Override
            public void run() {
                ItemStack enrichedItem = plugin.getItemManager().enrichItem(item);
                if (enrichedItem != null) {
                    // Find the item in inventory and replace it
                    for (int i = 0; i < player.getInventory().getSize(); i++) {
                        ItemStack invItem = player.getInventory().getItem(i);
                        if (invItem != null && invItem.isSimilar(item) && 
                            !plugin.getItemManager().hasItemValuerLore(invItem)) {
                            player.getInventory().setItem(i, enrichedItem);
                            break;
                        }
                    }
                }
            }
        }.runTaskLater(plugin, 1L);
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getWhoClicked();
        
        // Delay enrichment to ensure inventory changes are processed
        new BukkitRunnable() {
            @Override
            public void run() {
                // Check for new items that might need enrichment
                for (int i = 0; i < player.getInventory().getSize(); i++) {
                    ItemStack item = player.getInventory().getItem(i);
                    if (item != null && !plugin.getItemManager().hasItemValuerLore(item)) {
                        ItemStack enrichedItem = plugin.getItemManager().enrichItem(item);
                        if (enrichedItem != null) {
                            player.getInventory().setItem(i, enrichedItem);
                        }
                    }
                }
            }
        }.runTaskLater(plugin, 1L);
    }
    
    // Catch when players switch hotbar items
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        
        // Check the new item they're holding
        new BukkitRunnable() {
            @Override
            public void run() {
                ItemStack item = player.getInventory().getItem(event.getNewSlot());
                if (item != null && !plugin.getItemManager().hasItemValuerLore(item)) {
                    ItemStack enrichedItem = plugin.getItemManager().enrichItem(item);
                    if (enrichedItem != null) {
                        player.getInventory().setItem(event.getNewSlot(), enrichedItem);
                    }
                }
            }
        }.runTaskLater(plugin, 1L);
    }
    
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        ItemStack item = event.getItemDrop().getItemStack();
        
        // Remove our lore when dropping items to prevent lore accumulation
        if (plugin.getItemManager().hasItemValuerLore(item)) {
            ItemStack cleanItem = plugin.getItemManager().removeItemValuerLore(item);
            event.getItemDrop().setItemStack(cleanItem);
        }
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        
        // Scan inventory after respawn (in case they got items from commands)
        new BukkitRunnable() {
            @Override
            public void run() {
                scanAndEnrichInventory(player);
            }
        }.runTaskLater(plugin, 20L);
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getPlayer();
        
        // Quick scan when opening inventory to catch any new items
        new BukkitRunnable() {
            @Override
            public void run() {
                scanAndEnrichInventory(player);
            }
        }.runTaskLater(plugin, 1L);
    }
    
    // Cleanup when plugin disables
    public void shutdown() {
        if (inventoryScanner != null) {
            inventoryScanner.cancel();
        }
    }
} 