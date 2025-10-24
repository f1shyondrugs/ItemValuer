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
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;

public class ActionBarListener implements Listener {
    private final ItemValuer plugin;
    
    public ActionBarListener(ItemValuer plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getNewSlot());
        
        if (item != null && item.getType() != Material.AIR) {
            showItemInfoActionBar(player, item);
        } else {
            // Clear action bar when no item is held
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(""));
        }
    }
    
    private void showItemInfoActionBar(Player player, ItemStack item) {
        Material material = item.getType();
        Integer customModelData = plugin.getItemManager().getItemCustomModelData(item);
        ItemData itemData = plugin.getDatabaseManager().getItemData(material, customModelData);
        
        if (itemData != null) {
            String rarityColor = getRarityColor(itemData.getRarity());
            String message = String.format("§bPrice: §f$%.2f §8| %sRarity: §f%s",
                    itemData.getPrice(),
                    rarityColor,
                    itemData.getRarity());
            
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(message));
        } else {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(""));
        }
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