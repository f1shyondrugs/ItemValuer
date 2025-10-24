package com.f1shy312.itemvaluer.managers;

import com.f1shy312.itemvaluer.ItemValuer;
import com.f1shy312.itemvaluer.models.ItemData;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ItemManager {
    private final ItemValuer plugin;
    private static final String LORE_MARKER = "§8[ItemValuer]";
    
    public ItemManager(ItemValuer plugin) {
        this.plugin = plugin;
    }
    
    public void enrichPlayerInventory(Player player) {
        Inventory inventory = player.getInventory();
        
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item != null && item.getType() != Material.AIR) {
                ItemStack enrichedItem = enrichItem(item);
                if (enrichedItem != null) {
                    inventory.setItem(i, enrichedItem);
                }
            }
        }
    }
    
    public ItemStack enrichItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        
        // Check if item already has our lore
        if (hasItemValuerLore(item)) {
            return null;
        }
        
        Material material = item.getType();
        Integer customModelData = null;
        
        if (item.hasItemMeta() && item.getItemMeta().hasCustomModelData()) {
            customModelData = item.getItemMeta().getCustomModelData();
        }
        
        ItemData itemData = plugin.getDatabaseManager().getItemData(material, customModelData);
        if (itemData == null) {
            return null;
        }
        
        // Clone the item to avoid modifying the original
        ItemStack enrichedItem = item.clone();
        ItemMeta meta = enrichedItem.getItemMeta();
        
        if (meta == null) {
            return null;
        }
        
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        
        // Add our custom lore with nice formatting
        if (!lore.isEmpty()) {
            lore.add(""); // Add empty line for separation
        }
        
        lore.add(LORE_MARKER);
        lore.add("§8» §bPrice: §f$" + String.format("%.2f", itemData.getPrice()));
        
        String rarityColor = getRarityColor(itemData.getRarity());
        lore.add("§8» " + rarityColor + "Rarity: §f" + itemData.getRarity());
        
        meta.setLore(lore);
        enrichedItem.setItemMeta(meta);
        
        return enrichedItem;
    }
    
    public boolean hasItemValuerLore(ItemStack item) {
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasLore()) {
            return false;
        }
        
        List<String> lore = item.getItemMeta().getLore();
        return lore.contains(LORE_MARKER);
    }
    
    public ItemStack removeItemValuerLore(ItemStack item) {
        if (item == null || !hasItemValuerLore(item)) {
            return item;
        }
        
        ItemStack cleanItem = item.clone();
        ItemMeta meta = cleanItem.getItemMeta();
        List<String> lore = new ArrayList<>(meta.getLore());
        
        // Find the marker and remove it plus the following 2 lines
        int markerIndex = lore.indexOf(LORE_MARKER);
        if (markerIndex != -1) {
            // Remove the marker and the next 2 lines (price, rarity)
            for (int i = 0; i < 3 && markerIndex < lore.size(); i++) {
                lore.remove(markerIndex);
            }
            
            // Remove empty line before marker if it exists
            if (markerIndex > 0 && markerIndex <= lore.size() && 
                lore.get(markerIndex - 1).trim().isEmpty()) {
                lore.remove(markerIndex - 1);
            }
        }
        
        if (lore.isEmpty()) {
            meta.setLore(null);
        } else {
            meta.setLore(lore);
        }
        
        cleanItem.setItemMeta(meta);
        return cleanItem;
    }
    
    public Material getItemMaterial(ItemStack item) {
        return item != null ? item.getType() : null;
    }
    
    public Integer getItemCustomModelData(ItemStack item) {
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasCustomModelData()) {
            return null;
        }
        return item.getItemMeta().getCustomModelData();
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
    
    public void refreshPlayerInventory(Player player) {
        // Remove existing lore first, then re-enrich
        Inventory inventory = player.getInventory();
        
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item != null && hasItemValuerLore(item)) {
                ItemStack cleanItem = removeItemValuerLore(item);
                ItemStack enrichedItem = enrichItem(cleanItem);
                inventory.setItem(i, enrichedItem != null ? enrichedItem : cleanItem);
            }
        }
    }
} 