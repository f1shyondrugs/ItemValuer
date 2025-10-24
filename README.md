# ItemValuer - Minecraft Spigot Plugin

**Author:** Das_F1sHy312  
**Website:** f1shy312.com  
**Version:** 1.0.0

## 📖 Overview

ItemValuer is a comprehensive Minecraft plugin that enriches player inventory items with custom lore showing their **value**, **price**, and **rarity** based on data stored in a remote MySQL database. The plugin automatically scans all items in player inventories and appends metadata lore with beautiful color-coded information.

## ✨ Features

- **🔍 Automatic Item Scanning**: Scans player inventories on join and item pickup
- **🗄️ MySQL Database Integration**: Connects to remote MySQL database for item data
- **🎨 Color-Coded Rarity System**: 7 different rarity levels with unique colors
- **⚡ Performance Optimized**: Uses connection pooling and caching for optimal performance
- **🛠️ Admin Commands**: Full command system for managing the item database
- **🔧 Highly Configurable**: Extensive configuration options
- **📦 Auto-Population**: Automatically populates database with balanced vanilla item data
- **🎯 Custom Model Data Support**: Supports custom items with CustomModelData

## 🌈 Rarity System

| Rarity    | Color Code | Example Lore        |
|-----------|------------|---------------------|
| COMMON    | `§7`       | `§7Rarity: COMMON`  |
| UNCOMMON  | `§a`       | `§aRarity: UNCOMMON`|
| RARE      | `§9`       | `§9Rarity: RARE`    |
| EPIC      | `§5`       | `§5Rarity: EPIC`    |
| LEGENDARY | `§6`       | `§6Rarity: LEGENDARY`|
| MYTHIC    | `§d`       | `§dRarity: MYTHIC`  |
| SECRET    | `§4§l`     | `§4§lRarity: SECRET`|

## 📦 Installation

1. **Download** the latest release JAR file
2. **Place** the JAR file in your server's `plugins/` directory
3. **Start** your server to generate the configuration files
4. **Configure** the database settings in `config.yml`
5. **Restart** your server

## 🗄️ Database Setup

The plugin connects to a MySQL database with the following structure:

```sql
CREATE TABLE items (
    material VARCHAR(255) NOT NULL,
    value INT NOT NULL,
    price DOUBLE NOT NULL,
    rarity VARCHAR(20) NOT NULL,
    custommodeldata INT NULL,
    PRIMARY KEY (material, custommodeldata)
);
```

## 🛠️ Commands

All commands require the `itemvaluer.admin` permission (default: op).

### `/itemdb view`
View the database information for the item you're currently holding.

### `/itemdb set <field> <value>`
Update a specific field for the held item.
- **Fields**: `value`, `price`, `rarity`
- **Example**: `/itemdb set value 1500`

### `/itemdb add`
Add the held item to the database with default values.

### `/itemdb reload`
Reload the plugin configuration and refresh all player inventories.

### `/itemdb reset [confirm]`
Reset the database to vanilla items with balanced default values.
- Use `/itemdb reset confirm` to execute the reset.

## ⚙️ Configuration

The plugin is highly configurable through the `config.yml` file:

```yaml
# Database settings
database:
  host: 
  port: 
  database: 
  username: 
  password: 

# Plugin behavior
settings:
  enrich-on-join: true
  enrich-on-pickup: true
  remove-lore-on-drop: true
  enrichment-delay: 1
  auto-populate-vanilla: true

# Lore formatting
lore:
  value-format: "§eValue: %value%"
  price-format: "§bPrice: $%price%"
  rarity-format: "Rarity: %rarity%"
```

## 🔒 Permissions

- `itemvaluer.admin` - Access to all ItemValuer commands (default: op)

## 🏗️ Building from Source

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Build Steps
```bash
git clone https://github.com/yourusername/ItemValuer.git
cd ItemValuer
mvn clean package
```

The compiled JAR will be in the `target/` directory.

## 🐛 Troubleshooting

### Common Issues

**Database Connection Failed**
- Check your database credentials in `config.yml`
- Ensure the MySQL server is accessible from your Minecraft server
- Verify the database and table exist

**Items Not Being Enriched**
- Check if the item exists in the database using `/itemdb view`
- Ensure the plugin has proper permissions
- Try reloading with `/itemdb reload`

**Performance Issues**
- Adjust connection pool settings in `config.yml`
- Consider reducing the number of items in the database
- Check server resources and MySQL performance

## 📝 API for Developers

ItemValuer provides a simple API for other plugins:

```java
// Get the ItemValuer instance
ItemValuer plugin = (ItemValuer) Bukkit.getPluginManager().getPlugin("ItemValuer");

// Get item data
ItemData data = plugin.getDatabaseManager().getItemData(Material.DIAMOND_SWORD, null);

// Enrich an item
ItemStack enrichedItem = plugin.getItemManager().enrichItem(itemStack);
```

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests if applicable
5. Submit a pull request

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- **Spigot Team** for the excellent Bukkit/Spigot API
- **MySQL** for the reliable database system
- **HikariCP** for efficient connection pooling

## 📞 Support

For support, please:
1. Check the troubleshooting section above
2. Create an issue on GitHub
3. Contact Das_F1sHy312 through the website: f1shy312.com

---

**Made with ❤️ by Das_F1sHy312** 