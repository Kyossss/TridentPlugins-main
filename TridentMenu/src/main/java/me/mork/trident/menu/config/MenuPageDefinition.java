package me.mork.trident.menu.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.LinkedHashMap;
import java.util.Map;

public record MenuPageDefinition(
        String id,
        Map<String, MenuItemDefinition> items
) {

    public static Map<String, MenuPageDefinition> parse(ConfigurationSection section) {
        Map<String, MenuPageDefinition> pages = new LinkedHashMap<>();
        if (section == null) return pages;

        for (String key : section.getKeys(false)) {
            ConfigurationSection pageSec = section.getConfigurationSection(key);
            pages.put(key, new MenuPageDefinition(
                    key,
                    MenuItemDefinition.parse(pageSec.getConfigurationSection("items"))
            ));
        }
        return pages;
    }
}
