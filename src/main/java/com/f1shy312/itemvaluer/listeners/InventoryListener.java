package com.f1shy312.itemvaluer.listeners;

import com.f1shy312.itemvaluer.ItemValuer;
import com.f1shy312.itemvaluer.models.ItemData;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;

public class InventoryListener implements Listener {
    private final ItemValuer plugin;
    
    public InventoryListener(ItemValuer plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getNewSlot());
        
        if (item != null && item.getType() != Material.AIR) {
            showItemInfo(player, item);
        }
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getWhoClicked();
        ItemStack item = event.getCurrentItem();
        
        if (item != null && item.getType() != Material.AIR) {
            // Show info after a short delay to ensure the click is processed
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                showItemInfo(player, item);
            }, 1L);
        }
    }
    
    private void showItemInfo(Player player, ItemStack item) {
        Material material = item.getType();
        Integer customModelData = plugin.getItemManager().getItemCustomModelData(item);
        ItemData itemData = plugin.getDatabaseManager().getItemData(material, customModelData);
        
        if (itemData != null) {
            // Clear previous messages and show new info
            player.sendMessage("");
            player.sendMessage("§8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
            player.sendMessage("§f" + getDisplayName(item) + " §8- §7Item Information");
            player.sendMessage("§bPrice: §f$" + String.format("%.2f", itemData.getPrice()));
            
            String rarityColor = getRarityColor(itemData.getRarity());
            player.sendMessage(rarityColor + "Rarity: §f" + itemData.getRarity());
            player.sendMessage("§8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        }
    }
    
    private String getDisplayName(ItemStack item) {
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return item.getItemMeta().getDisplayName();
        }
        
        // Convert material name to readable format
        String name = item.getType().name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder result = new StringBuilder();
        
        for (String word : words) {
            if (result.length() > 0) result.append(" ");
            result.append(word.substring(0, 1).toUpperCase()).append(word.substring(1));
        }
        
        return result.toString();
    }
    
    private String getRarityColor(String rarity) {
        switch (rarity.toUpperCase()) {
            case "COMMON": return "§7";
            case "UNCOMMON": return "§a";
            case "RARE": return "§9";
            case "EPIC": return "§5";
            case "LEGENDARY": return "§6";
            case "MYTHIC": return "§d";
            case "SECRET": return "§4§l";
            default: return "§7";
        }
    }
} 