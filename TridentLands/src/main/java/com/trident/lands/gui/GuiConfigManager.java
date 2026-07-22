package com.trident.lands.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GuiConfigManager {

    private final JavaPlugin plugin;
    private final File guiFile;
    private YamlConfiguration guiConfig;
    private final Map<String, MenuDefinition> menus = new HashMap<>();
    private MenuItemDefinition fillerItem;
    private String templateMenuId;

    public GuiConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.guiFile = new File(plugin.getDataFolder(), "gui.yml");
    }

    public void reload() {
        if (!guiFile.exists()) {
            plugin.saveResource("gui.yml", false);
        }
        guiConfig = YamlConfiguration.loadConfiguration(guiFile);
        menus.clear();
        ConfigurationSection global = guiConfig.getConfigurationSection("gui");
        if (global != null) {
            templateMenuId = global.getString("template");
            ConfigurationSection filler = global.getConfigurationSection("filler");
            if (filler != null) {
                Material material = Material.matchMaterial(filler.getString("material", "GRAY_STAINED_GLASS_PANE"));
                if (material == null) {
                    material = Material.GRAY_STAINED_GLASS_PANE;
                }
                fillerItem = new MenuItemDefinition(
                        "__filler__",
                        -1,
                        material,
                        filler.getString("name", " "),
                        filler.getStringList("lore"),
                        filler.isInt("custom-model-data") ? filler.getInt("custom-model-data") : null
                );
            }
        }

        for (String menuId : guiConfig.getKeys(false)) {
            if ("gui".equalsIgnoreCase(menuId)) {
                continue;
            }
            ConfigurationSection section = guiConfig.getConfigurationSection(menuId);
            if (section == null) {
                continue;
            }
            String title = section.getString("title", "&8Menu");
            int size = section.getInt("size", 27);
            Map<String, MenuItemDefinition> items = new HashMap<>();
            for (String child : section.getKeys(false)) {
                if ("title".equalsIgnoreCase(child) || "size".equalsIgnoreCase(child)) {
                    continue;
                }
                ConfigurationSection itemSec = section.getConfigurationSection(child);
                if (itemSec == null) {
                    continue;
                }
                Material material = Material.matchMaterial(itemSec.getString("material", "STONE"));
                if (material == null) {
                    material = Material.STONE;
                }
                items.put(child, new MenuItemDefinition(
                        child,
                        itemSec.getInt("slot", 0),
                        material,
                        itemSec.getString("name", "&fItem"),
                        itemSec.getStringList("lore"),
                        itemSec.isInt("custom-model-data") ? itemSec.getInt("custom-model-data") : null
                ));
            }
            menus.put(menuId, new MenuDefinition(menuId, title, size, items));
        }
    }

    public MenuDefinition menu(String id) {
        return menus.get(id);
    }

    public List<String> loreOrEmpty(List<String> lore) {
        return lore == null ? List.of() : lore;
    }

    public MenuItemDefinition fillerItem() {
        return fillerItem;
    }

    public String templateMenuId() {
        return templateMenuId;
    }
}
