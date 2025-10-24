package com.f1shy312.itemvaluer.commands;

import com.f1shy312.itemvaluer.ItemValuer;
import com.f1shy312.itemvaluer.models.ItemData;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;

public class ItemDbCommand implements CommandExecutor {
    private final ItemValuer plugin;
    private static final List<String> VALID_RARITIES = Arrays.asList(
            "COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "SECRET"
    );
    
    public ItemDbCommand(ItemValuer plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("itemvaluer.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command!");
            return true;
        }
        
        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "view":
                handleView(sender);
                break;
            case "set":
                handleSet(sender, args);
                break;
            case "add":
                handleAdd(sender);
                break;
            case "reload":
                handleReload(sender);
                break;
            case "reset":
                if (args.length > 1 && args[1].equalsIgnoreCase("confirm")) {
                    handleResetConfirm(sender);
                } else {
                    handleReset(sender);
                }
                break;
            case "scan":
                handleScan(sender);
                break;
            case "check":
                handleCheck(sender, args);
                break;
            case "update":
                handleUpdate(sender, args);
                break;
            default:
                sendUsage(sender);
                break;
        }
        
        return true;
    }
    
    private void sendUsage(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== ItemValuer Commands ===");
        sender.sendMessage(ChatColor.YELLOW + "/itemdb view" + ChatColor.WHITE + " - View data for held item");
        sender.sendMessage(ChatColor.YELLOW + "/itemdb set <field> <value>" + ChatColor.WHITE + " - Update held item");
        sender.sendMessage(ChatColor.YELLOW + "/itemdb add" + ChatColor.WHITE + " - Add held item to database");
        sender.sendMessage(ChatColor.YELLOW + "/itemdb reload" + ChatColor.WHITE + " - Reload plugin cache");
        sender.sendMessage(ChatColor.YELLOW + "/itemdb reset" + ChatColor.WHITE + " - Reset to vanilla items");
        sender.sendMessage(ChatColor.YELLOW + "/itemdb scan" + ChatColor.WHITE + " - Scan all inventories now");
        sender.sendMessage(ChatColor.YELLOW + "/itemdb check <player>" + ChatColor.WHITE + " - Check player's inventory");
        sender.sendMessage(ChatColor.YELLOW + "/itemdb update <player>" + ChatColor.WHITE + " - Update player's inventory");
        sender.sendMessage(ChatColor.GRAY + "Fields: value, price, rarity");
        sender.sendMessage(ChatColor.GRAY + "Rarities: " + String.join(", ", VALID_RARITIES));
    }
    
    private void handleView(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
            return;
        }
        
        Player player = (Player) sender;
        ItemStack item = player.getInventory().getItemInMainHand();
        
        if (item == null || item.getType() == Material.AIR) {
            sender.sendMessage(ChatColor.RED + "You must be holding an item!");
            return;
        }
        
        Material material = item.getType();
        Integer customModelData = plugin.getItemManager().getItemCustomModelData(item);
        ItemData itemData = plugin.getDatabaseManager().getItemData(material, customModelData);
        
        if (itemData == null) {
            sender.sendMessage(ChatColor.RED + "No data found for " + material.name() + 
                             (customModelData != null ? " (CMD: " + customModelData + ")" : ""));
            return;
        }
        
        sender.sendMessage(ChatColor.GOLD + "=== Item Data ===");
        sender.sendMessage(ChatColor.YELLOW + "Material: " + ChatColor.WHITE + material.name());
        if (customModelData != null) {
            sender.sendMessage(ChatColor.YELLOW + "Custom Model Data: " + ChatColor.WHITE + customModelData);
        }
        sender.sendMessage(ChatColor.YELLOW + "Value: " + ChatColor.WHITE + itemData.getValue());
        sender.sendMessage(ChatColor.YELLOW + "Price: " + ChatColor.WHITE + "$" + String.format("%.2f", itemData.getPrice()));
        sender.sendMessage(ChatColor.YELLOW + "Rarity: " + ChatColor.WHITE + itemData.getRarity());
    }
    
    private void handleSet(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
            return;
        }
        
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /itemdb set <field> <value>");
            sender.sendMessage(ChatColor.GRAY + "Fields: value, price, rarity");
            return;
        }
        
        Player player = (Player) sender;
        ItemStack item = player.getInventory().getItemInMainHand();
        
        if (item == null || item.getType() == Material.AIR) {
            sender.sendMessage(ChatColor.RED + "You must be holding an item!");
            return;
        }
        
        Material material = item.getType();
        Integer customModelData = plugin.getItemManager().getItemCustomModelData(item);
        String field = args[1].toLowerCase();
        String valueStr = args[2];
        
        // Validate field
        if (!Arrays.asList("value", "price", "rarity").contains(field)) {
            sender.sendMessage(ChatColor.RED + "Invalid field! Use: value, price, or rarity");
            return;
        }
        
        // Validate and parse value
        Object value;
        try {
            switch (field) {
                case "value":
                    value = Integer.parseInt(valueStr);
                    if ((Integer) value < 0) {
                        sender.sendMessage(ChatColor.RED + "Value must be positive!");
                        return;
                    }
                    break;
                case "price":
                    value = Double.parseDouble(valueStr);
                    if ((Double) value < 0) {
                        sender.sendMessage(ChatColor.RED + "Price must be positive!");
                        return;
                    }
                    break;
                case "rarity":
                    value = valueStr.toUpperCase();
                    if (!VALID_RARITIES.contains(value)) {
                        sender.sendMessage(ChatColor.RED + "Invalid rarity! Valid options: " + 
                                         String.join(", ", VALID_RARITIES));
                        return;
                    }
                    break;
                default:
                    return;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Invalid number format!");
            return;
        }
        
        // Check if item exists in database
        ItemData existingData = plugin.getDatabaseManager().getItemData(material, customModelData);
        if (existingData == null) {
            sender.sendMessage(ChatColor.RED + "Item not found in database! Use '/itemdb add' first.");
            return;
        }
        
        // Update the database
        plugin.getDatabaseManager().updateItemData(material, customModelData, field, value);
        sender.sendMessage(ChatColor.GREEN + "Updated " + field + " to " + value + " for " + material.name());
        
        // Refresh player inventory
        plugin.getItemManager().refreshPlayerInventory(player);
    }
    
    private void handleAdd(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
            return;
        }
        
        Player player = (Player) sender;
        ItemStack item = player.getInventory().getItemInMainHand();
        
        if (item == null || item.getType() == Material.AIR) {
            sender.sendMessage(ChatColor.RED + "You must be holding an item!");
            return;
        }
        
        Material material = item.getType();
        Integer customModelData = plugin.getItemManager().getItemCustomModelData(item);
        
        // Check if item already exists
        ItemData existingData = plugin.getDatabaseManager().getItemData(material, customModelData);
        if (existingData != null) {
            sender.sendMessage(ChatColor.RED + "Item already exists in database! Use '/itemdb set' to update.");
            return;
        }
        
        // Add with default values
        int defaultValue = 100;
        double defaultPrice = 50.0;
        String defaultRarity = "COMMON";
        
        plugin.getDatabaseManager().addItemData(material, customModelData, defaultValue, defaultPrice, defaultRarity);
        sender.sendMessage(ChatColor.GREEN + "Added " + material.name() + " to database with default values:");
        sender.sendMessage(ChatColor.YELLOW + "Value: " + defaultValue + ", Price: $" + defaultPrice + ", Rarity: " + defaultRarity);
        
        // Refresh player inventory
        plugin.getItemManager().refreshPlayerInventory(player);
    }
    
    private void handleReload(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "Reloading ItemValuer cache...");
        
        plugin.getDatabaseManager().loadItemCache();
        
        // Refresh all online players' inventories
        plugin.getServer().getOnlinePlayers().forEach(player -> 
            plugin.getItemManager().refreshPlayerInventory(player)
        );
        
        sender.sendMessage(ChatColor.GREEN + "ItemValuer cache reloaded successfully!");
    }
    
    private void handleReset(CommandSender sender) {
        sender.sendMessage(ChatColor.RED + "WARNING: This will delete ALL custom item data and reset to vanilla items!");
        sender.sendMessage(ChatColor.RED + "Use '/itemdb reset confirm' to proceed.");
        
        // This is a simplified confirmation - in production you might want a more sophisticated system
        if (sender instanceof Player) {
            Player player = (Player) sender;
            sender.sendMessage(ChatColor.GRAY + "Type the command again with 'confirm' to proceed.");
        }
    }
    
    private void handleResetConfirm(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "Resetting database to vanilla items...");
        
        plugin.getDatabaseManager().resetToVanillaItems();
        
        // Refresh all online players' inventories
        plugin.getServer().getOnlinePlayers().forEach(player -> 
            plugin.getItemManager().refreshPlayerInventory(player)
        );
        
        sender.sendMessage(ChatColor.GREEN + "Database has been reset to vanilla items!");
    }
    
    private void handleScan(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "Scanning all online players' inventories...");
        
        int playersScanned = 0;
        int itemsEnriched = 0;
        
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            playersScanned++;
            for (int i = 0; i < player.getInventory().getSize(); i++) {
                ItemStack item = player.getInventory().getItem(i);
                if (item != null && !plugin.getItemManager().hasItemValuerLore(item)) {
                    ItemStack enrichedItem = plugin.getItemManager().enrichItem(item);
                    if (enrichedItem != null) {
                        player.getInventory().setItem(i, enrichedItem);
                        itemsEnriched++;
                    }
                }
            }
        }
        
        sender.sendMessage(ChatColor.GREEN + "Scan complete! Scanned " + playersScanned + 
                         " players and enriched " + itemsEnriched + " items.");
    }
    
    private void handleCheck(CommandSender sender, String[] args) {
        if (!sender.hasPermission("itemvaluer.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command!");
            return;
        }
        
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /itemdb check <player>");
            return;
        }
        
        Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player '" + args[1] + "' not found or offline!");
            return;
        }
        
        sender.sendMessage(ChatColor.YELLOW + "Checking " + target.getName() + "'s inventory...");
        
        int totalItems = 0;
        int enrichedItems = 0;
        int unenrichedItems = 0;
        int databaseItems = 0;
        int unknownItems = 0;
        
        for (int i = 0; i < target.getInventory().getSize(); i++) {
            ItemStack item = target.getInventory().getItem(i);
            if (item != null && item.getType() != org.bukkit.Material.AIR) {
                totalItems++;
                
                boolean hasLore = plugin.getItemManager().hasItemValuerLore(item);
                if (hasLore) {
                    enrichedItems++;
                } else {
                    unenrichedItems++;
                }
                
                // Check if item exists in database
                org.bukkit.Material material = item.getType();
                Integer customModelData = plugin.getItemManager().getItemCustomModelData(item);
                if (plugin.getDatabaseManager().getItemData(material, customModelData) != null) {
                    databaseItems++;
                } else {
                    unknownItems++;
                }
            }
        }
        
        sender.sendMessage(ChatColor.GOLD + "=== " + target.getName() + "'s Inventory Report ===");
        sender.sendMessage(ChatColor.YELLOW + "Total Items: " + ChatColor.WHITE + totalItems);
        sender.sendMessage(ChatColor.GREEN + "Enriched Items: " + ChatColor.WHITE + enrichedItems);
        sender.sendMessage(ChatColor.RED + "Unenriched Items: " + ChatColor.WHITE + unenrichedItems);
        sender.sendMessage(ChatColor.BLUE + "Database Items: " + ChatColor.WHITE + databaseItems);
        sender.sendMessage(ChatColor.GRAY + "Unknown Items: " + ChatColor.WHITE + unknownItems);
        
        if (unenrichedItems > 0) {
            sender.sendMessage(ChatColor.YELLOW + "Use '/itemdb update " + target.getName() + 
                             "' to enrich unenriched items.");
        }
    }
    
    private void handleUpdate(CommandSender sender, String[] args) {
        if (!sender.hasPermission("itemvaluer.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command!");
            return;
        }
        
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /itemdb update <player>");
            return;
        }
        
        Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player '" + args[1] + "' not found or offline!");
            return;
        }
        
        sender.sendMessage(ChatColor.YELLOW + "Updating " + target.getName() + "'s inventory...");
        
        int itemsEnriched = 0;
        
        for (int i = 0; i < target.getInventory().getSize(); i++) {
            ItemStack item = target.getInventory().getItem(i);
            if (item != null && !plugin.getItemManager().hasItemValuerLore(item)) {
                ItemStack enrichedItem = plugin.getItemManager().enrichItem(item);
                if (enrichedItem != null) {
                    target.getInventory().setItem(i, enrichedItem);
                    itemsEnriched++;
                }
            }
        }
        
        sender.sendMessage(ChatColor.GREEN + "Update complete! Enriched " + itemsEnriched + 
                         " items in " + target.getName() + "'s inventory.");
        
        // Notify the target player
        target.sendMessage(ChatColor.GREEN + "Your inventory has been updated with item information!");
    }
} 