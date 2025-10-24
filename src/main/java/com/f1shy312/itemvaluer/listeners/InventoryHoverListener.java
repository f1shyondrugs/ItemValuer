package com.f1shy312.itemvaluer.listeners;

import com.f1shy312.itemvaluer.ItemValuer;
import com.f1shy312.itemvaluer.models.ItemData;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

public class InventoryHoverListener implements Listener {
    private final ItemValuer plugin;
    
    public InventoryHoverListener(ItemValuer plugin) {
        this.plugin = plugin;
    }
    
    // Simple approach: Show info when clicking/interacting with any item in inventory
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getWhoClicked();
        
        // Get the item that was clicked
        ItemStack clickedItem = event.getCurrentItem();
        
        // Also check cursor item (item being held)
        ItemStack cursorItem = event.getCursor();
        
        // Show info for the clicked item first
        if (clickedItem != null && clickedItem.getType() != Material.AIR) {
            showItemInfo(player, clickedItem);
        }
        // If no clicked item, show cursor item
        else if (cursorItem != null && cursorItem.getType() != Material.AIR) {
            showItemInfo(player, cursorItem);
        }
        // If clicking empty slot, clear the display
        else {
            clearDisplay(player);
        }
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getPlayer();
        clearDisplay(player);
    }
    
    private void showItemInfo(Player player, ItemStack item) {
        Material material = item.getType();
        Integer customModelData = plugin.getItemManager().getItemCustomModelData(item);
        ItemData itemData = plugin.getDatabaseManager().getItemData(material, customModelData);
        
        if (itemData != null) {
            String rarityColor = getRarityColor(itemData.getRarity());
            String message = String.format("§7» §bPrice: §f$%.2f §8| %sRarity: §f%s",
                    itemData.getPrice(),
                    rarityColor,
                    itemData.getRarity());
            
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(message));
        } else {
            // Show that no data was found
            String displayName = getDisplayName(item);
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, 
                new TextComponent("§7» §f" + displayName + " §8- §7No data available"));
        }
    }
    
    private void clearDisplay(Player player) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(""));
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