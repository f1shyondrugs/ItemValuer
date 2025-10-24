package com.f1shy312.itemvaluer.listeners;

import com.f1shy312.itemvaluer.ItemValuer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerListener implements Listener {
    private final ItemValuer plugin;
    
    public PlayerListener(ItemValuer plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        // Check if we should show welcome message
        if (plugin.getConfig().getBoolean("settings.show-welcome-message", true)) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                String displayMethod = plugin.getConfig().getString("settings.display-method", "hover");
                
                player.sendMessage("§8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
                player.sendMessage("§6§lItemValuer §8- §7Item Information System");
                
                switch (displayMethod.toLowerCase()) {
                    case "lore":
                        player.sendMessage("§7Items will automatically show beautiful price and rarity info in their lore!");
                        break;
                    case "chat":
                        player.sendMessage("§7Hold or click items to see their price and rarity in chat!");
                        break;
                    case "actionbar":
                        player.sendMessage("§7Hold items to see their price and rarity above your hotbar!");
                        break;
                    case "hover":
                    default:
                        player.sendMessage("§7Click on items in your inventory to see their price and rarity!");
                        break;
                }
                
                player.sendMessage("§8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
            }, 40L); // Wait 2 seconds
        }
        
        // If using lore mode, enrich the player's inventory
        String displayMethod = plugin.getConfig().getString("settings.display-method", "hover").toLowerCase();
        if ("lore".equals(displayMethod)) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                plugin.getItemManager().enrichPlayerInventory(player);
            }, 20L); // Wait 1 second
        }
    }
} 