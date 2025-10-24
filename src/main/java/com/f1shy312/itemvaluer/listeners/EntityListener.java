package com.f1shy312.itemvaluer.listeners;

import com.f1shy312.itemvaluer.ItemValuer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.ItemStack;

public class EntityListener implements Listener {
    private final ItemValuer plugin;
    
    public EntityListener(ItemValuer plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onItemSpawn(ItemSpawnEvent event) {
        // Only process if using lore display method
        String displayMethod = plugin.getConfig().getString("settings.display-method", "hover").toLowerCase();
        if (!"lore".equals(displayMethod)) {
            return;
        }
        
        ItemStack item = event.getEntity().getItemStack();
        
        // Run async to avoid blocking the main thread
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            ItemStack enrichedItem = plugin.getItemManager().enrichItem(item);
            
            // Update the item on the main thread
            if (enrichedItem != null) {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    // Make sure the entity still exists
                    if (event.getEntity().isValid() && !event.getEntity().isDead()) {
                        event.getEntity().setItemStack(enrichedItem);
                    }
                });
            }
        });
    }
} 