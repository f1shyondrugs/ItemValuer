package com.f1shy312.itemvaluer.commands;

import com.f1shy312.itemvaluer.ItemValuer;
import com.f1shy312.itemvaluer.models.ItemData;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.*;

public class SellCommand implements CommandExecutor, TabCompleter {
    private final ItemValuer plugin;
    private Economy economy;
    
    public SellCommand(ItemValuer plugin) {
        this.plugin = plugin;
        setupEconomy();
    }
    
    private void setupEconomy() {
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            plugin.getLogger().warning("Vault not found! Sell command will show prices but not give money.");
            return;
        }
        
        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            plugin.getLogger().warning("No economy plugin found! Sell command will show prices but not give money.");
            return;
        }
        
        economy = rsp.getProvider();
        plugin.getLogger().info("Economy integration enabled with " + economy.getName());
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cOnly players can use this command!");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (!player.hasPermission("itemvaluer.sell")) {
            player.sendMessage("§cYou don't have permission to use this command!");
            return true;
        }
        
        if (!plugin.getConfig().getBoolean("sell.enabled", true)) {
            player.sendMessage("§cSell commands are currently disabled!");
            return true;
        }
        
        if (command.getName().equalsIgnoreCase("sellall")) {
            return handleSellAll(player);
        }
        
        if (args.length == 0) {
            sendUsage(player);
            return true;
        }
        
        String target = args[0].toLowerCase();
        
        switch (target) {
            case "hand":
                return handleSellHand(player, args);
            case "all":
                return handleSellAll(player);
            default:
                return handleSellItem(player, args);
        }
    }
    
    private boolean handleSellHand(Player player, String[] args) {
        ItemStack item = player.getInventory().getItemInMainHand();
        
        if (item == null || item.getType() == Material.AIR) {
            player.sendMessage("§cYou're not holding any item!");
            return true;
        }
        
        int amount = item.getAmount();
        if (args.length > 1) {
            try {
                int requestedAmount = Integer.parseInt(args[1]);
                if (requestedAmount <= 0) {
                    player.sendMessage("§cAmount must be greater than 0!");
                    return true;
                }
                amount = Math.min(requestedAmount, item.getAmount());
            } catch (NumberFormatException e) {
                player.sendMessage("§cInvalid amount: " + args[1]);
                return true;
            }
        }
        
        return sellSpecificItem(player, item, amount);
    }
    
    private boolean handleSellAll(Player player) {
        Map<ItemStack, Integer> sellableItems = new HashMap<>();
        double totalValue = 0.0;
        
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() == Material.AIR) continue;
            
            Material material = item.getType();
            Integer customModelData = plugin.getItemManager().getItemCustomModelData(item);
            ItemData itemData = plugin.getDatabaseManager().getItemData(material, customModelData);
            
            double minPrice = plugin.getConfig().getDouble("sell.minimum-sellable-price", 0.01);
            if (itemData != null && itemData.getPrice() > minPrice) {
                double sellPrice = itemData.getPrice() * plugin.getConfig().getDouble("sell.price-multiplier", 1.0);
                sellableItems.put(item, item.getAmount());
                totalValue += sellPrice * item.getAmount();
            }
        }
        
        if (sellableItems.isEmpty()) {
            player.sendMessage("§cYou don't have any valuable items to sell!");
            return true;
        }
        
        // Remove items from inventory
        for (ItemStack item : sellableItems.keySet()) {
            player.getInventory().remove(item);
        }
        
        // Give money if economy is available
        if (economy != null) {
            economy.depositPlayer(player, totalValue);
            
            // Send title if enabled
            if (plugin.getConfig().getBoolean("sell.titles.enabled", true)) {
                String title = plugin.getConfig().getString("sell.titles.sell-all", "§6§l💰 SOLD ALL! 💰");
                String subtitle = "§a+$" + String.format("%.2f", totalValue);
                int fadeIn = plugin.getConfig().getInt("sell.titles.fade-in", 10);
                int stay = plugin.getConfig().getInt("sell.titles.stay", 60);
                int fadeOut = plugin.getConfig().getInt("sell.titles.fade-out", 20);
                player.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
            }
            
            player.sendMessage("§a§l✓ SOLD ALL ITEMS!");
            player.sendMessage("§7You sold §e" + sellableItems.size() + " §7different item types");
            player.sendMessage("§7Total earned: §6$" + String.format("%.2f", totalValue));
        } else {
            // Send title for evaluation mode
            if (plugin.getConfig().getBoolean("sell.titles.enabled", true)) {
                String title = plugin.getConfig().getString("sell.titles.evaluation", "§b§l📊 EVALUATED! 📊");
                String subtitle = "§7Worth: §6$" + String.format("%.2f", totalValue);
                int fadeIn = plugin.getConfig().getInt("sell.titles.fade-in", 10);
                int stay = plugin.getConfig().getInt("sell.titles.stay", 60);
                int fadeOut = plugin.getConfig().getInt("sell.titles.fade-out", 20);
                player.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
            }
            
            player.sendMessage("§a§l✓ ITEMS EVALUATED!");
            player.sendMessage("§7You would have earned: §6$" + String.format("%.2f", totalValue));
            player.sendMessage("§c(Economy plugin not available - no money given)");
        }
        
        return true;
    }
    
    private boolean handleSellItem(Player player, String[] args) {
        String itemName = args[0].toUpperCase().replace(" ", "_");
        Material material;
        
        try {
            material = Material.valueOf(itemName);
        } catch (IllegalArgumentException e) {
            player.sendMessage("§cUnknown item: " + args[0]);
            return true;
        }
        
        int amount = -1; // -1 means all of that item
        if (args.length > 1) {
            try {
                amount = Integer.parseInt(args[1]);
                if (amount <= 0) {
                    player.sendMessage("§cAmount must be greater than 0!");
                    return true;
                }
            } catch (NumberFormatException e) {
                player.sendMessage("§cInvalid amount: " + args[1]);
                return true;
            }
        }
        
        // Count how many of this item the player has
        int totalCount = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                totalCount += item.getAmount();
            }
        }
        
        if (totalCount == 0) {
            player.sendMessage("§cYou don't have any " + material.name().toLowerCase().replace("_", " ") + "!");
            return true;
        }
        
        int sellAmount = (amount == -1) ? totalCount : Math.min(amount, totalCount);
        
        // Create a representative item for price lookup
        ItemStack representativeItem = new ItemStack(material, 1);
        return sellSpecificItem(player, representativeItem, sellAmount);
    }
    
    private boolean sellSpecificItem(Player player, ItemStack item, int amount) {
        Material material = item.getType();
        Integer customModelData = plugin.getItemManager().getItemCustomModelData(item);
        ItemData itemData = plugin.getDatabaseManager().getItemData(material, customModelData);
        
        if (itemData == null) {
            player.sendMessage("§cThis item is not in the database!");
            return true;
        }
        
        double minPrice = plugin.getConfig().getDouble("sell.minimum-sellable-price", 0.01);
        if (itemData.getPrice() <= minPrice) {
            player.sendMessage("§cThis item has no value and cannot be sold!");
            return true;
        }
        
        // Remove items from inventory
        int removed = removeItemsFromInventory(player, material, customModelData, amount);
        
        if (removed == 0) {
            player.sendMessage("§cYou don't have enough of this item!");
            return true;
        }
        
        double sellPrice = itemData.getPrice() * plugin.getConfig().getDouble("sell.price-multiplier", 1.0);
        double totalValue = sellPrice * removed;
        
        // Give money if economy is available
        if (economy != null) {
            economy.depositPlayer(player, totalValue);
            
            // Send title based on value if enabled
            if (plugin.getConfig().getBoolean("sell.titles.enabled", true)) {
                String title = getTitleForValue(totalValue);
                String subtitle = "§a+$" + String.format("%.2f", totalValue);
                int fadeIn = plugin.getConfig().getInt("sell.titles.fade-in", 10);
                int stay = plugin.getConfig().getInt("sell.titles.stay", 60);
                int fadeOut = plugin.getConfig().getInt("sell.titles.fade-out", 20);
                player.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
            }
            
            player.sendMessage("§a§l✓ ITEM SOLD!");
        } else {
            // Send title for evaluation mode
            if (plugin.getConfig().getBoolean("sell.titles.enabled", true)) {
                String title = plugin.getConfig().getString("sell.titles.evaluation", "§b§l📊 EVALUATED! 📊");
                String subtitle = "§7Worth: §6$" + String.format("%.2f", totalValue);
                int fadeIn = plugin.getConfig().getInt("sell.titles.fade-in", 10);
                int stay = plugin.getConfig().getInt("sell.titles.stay", 60);
                int fadeOut = plugin.getConfig().getInt("sell.titles.fade-out", 20);
                player.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
            }
            
            player.sendMessage("§a§l✓ ITEM EVALUATED!");
        }
        
        if (plugin.getConfig().getBoolean("sell.show-detailed-info", true)) {
            String itemName = getDisplayName(item);
            player.sendMessage("§7Item: §f" + itemName);
            player.sendMessage("§7Amount: §e" + removed);
            player.sendMessage("§7Price per item: §6$" + String.format("%.2f", sellPrice));
            player.sendMessage("§7Total " + (economy != null ? "earned" : "value") + ": §6$" + String.format("%.2f", totalValue));
        } else {
            player.sendMessage("§7Total " + (economy != null ? "earned" : "value") + ": §6$" + String.format("%.2f", totalValue));
        }
        
        if (economy == null) {
            player.sendMessage("§c(Economy plugin not available - no money given)");
        }
        
        return true;
    }
    
    private int removeItemsFromInventory(Player player, Material material, Integer customModelData, int amount) {
        int remaining = amount;
        
        for (int i = 0; i < player.getInventory().getSize() && remaining > 0; i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item == null || item.getType() != material) continue;
            
            // Check custom model data match
            Integer itemCustomModelData = plugin.getItemManager().getItemCustomModelData(item);
            if (!Objects.equals(customModelData, itemCustomModelData)) continue;
            
            int itemAmount = item.getAmount();
            int toRemove = Math.min(remaining, itemAmount);
            
            if (toRemove == itemAmount) {
                player.getInventory().setItem(i, null);
            } else {
                item.setAmount(itemAmount - toRemove);
            }
            
            remaining -= toRemove;
        }
        
        return amount - remaining;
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
    
    private String getTitleForValue(double value) {
        if (value >= 10000) {
            return plugin.getConfig().getString("sell.titles.mega-sale", "§6§l🎉 MEGA SALE! 🎉");
        } else if (value >= 1000) {
            return plugin.getConfig().getString("sell.titles.big-sale", "§e§l💎 BIG SALE! 💎");
        } else if (value >= 100) {
            return plugin.getConfig().getString("sell.titles.nice-sale", "§a§l💰 NICE SALE! 💰");
        } else if (value >= 10) {
            return plugin.getConfig().getString("sell.titles.good-sale", "§2§l🪙 SOLD! 🪙");
        } else {
            return plugin.getConfig().getString("sell.titles.small-sale", "§7§l✨ SOLD! ✨");
        }
    }
    
    private void sendUsage(Player player) {
        player.sendMessage("§8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        player.sendMessage("§6§lSell Command Usage:");
        player.sendMessage("§e/sell hand §8- §7Sell the item in your hand");
        player.sendMessage("§e/sell hand <amount> §8- §7Sell a specific amount from hand");
        player.sendMessage("§e/sell <item> §8- §7Sell all of a specific item");
        player.sendMessage("§e/sell <item> <amount> §8- §7Sell a specific amount of an item");
        player.sendMessage("§e/sell all §8- §7Sell all valuable items");
        player.sendMessage("§e/sellall §8- §7Same as /sell all");
        player.sendMessage("§8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player) || !sender.hasPermission("itemvaluer.sell")) {
            return Collections.emptyList();
        }
        
        if (command.getName().equalsIgnoreCase("sellall")) {
            return Collections.emptyList();
        }
        
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            String input = args[0].toLowerCase();
            
            // Add basic options
            if ("hand".startsWith(input)) completions.add("hand");
            if ("all".startsWith(input)) completions.add("all");
            
            // Add materials that start with the input
            for (Material material : Material.values()) {
                String materialName = material.name().toLowerCase();
                if (materialName.startsWith(input) && material.isItem()) {
                    completions.add(materialName);
                }
            }
        } else if (args.length == 2) {
            // Amount suggestions
            completions.addAll(Arrays.asList("1", "8", "16", "32", "64"));
        }
        
        return completions;
    }
} 