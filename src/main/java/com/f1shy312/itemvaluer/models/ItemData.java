package com.f1shy312.itemvaluer.models;

import org.bukkit.Material;

public class ItemData {
    private final Material material;
    private final int value;
    private final double price;
    private final String rarity;
    private final Integer customModelData;
    
    public ItemData(Material material, int value, double price, String rarity, Integer customModelData) {
        this.material = material;
        this.value = value;
        this.price = price;
        this.rarity = rarity;
        this.customModelData = customModelData;
    }
    
    public Material getMaterial() {
        return material;
    }
    
    public int getValue() {
        return value;
    }
    
    public double getPrice() {
        return price;
    }
    
    public String getRarity() {
        return rarity;
    }
    
    public Integer getCustomModelData() {
        return customModelData;
    }
    
    public String getFormattedLore() {
        String rarityColor = getRarityColor(rarity);
        return new StringBuilder()
            .append("§8» §bPrice: §f$").append(String.format("%.2f", price)).append("\n")
            .append("§8» ").append(rarityColor).append("Rarity: §f").append(rarity)
            .toString();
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