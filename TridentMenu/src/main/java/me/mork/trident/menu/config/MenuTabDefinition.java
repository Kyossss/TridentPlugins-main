package me.mork.trident.menu.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.Map;

public record MenuTabDefinition(
        String id,
        int slot,
        MenuIcon icon,
        String page,
        String title
) {

    public static Map<String, MenuTabDefinition> parse(ConfigurationSection section) {
        Map<String, MenuTabDefinition> tabs = new HashMap<>();
        if (section == null) return tabs;

        for (String key : section.getKeys(false)) {
            ConfigurationSection tab = section.getConfigurationSection(key);

            tabs.put(key, new MenuTabDefinition(
                    key,
                    tab.getInt("slot"),
                    MenuIcon.from(tab.getConfigurationSection("icon")),
                    tab.getString("page"),
                    tab.getString("title")
            ));
        }
        return tabs;
    }
}
