package me.mork.trident.menu.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Map;

public record MenuDefinition(
        String id,
        String title,
        int size,
        Map<String, MenuPageDefinition> pages,
        Map<String, MenuTabDefinition> tabs
) {

    /**
     * Parses a menu from the ROOT YAML section.
     *
     * Expected structure:
     *
     * menu:
     *   id: profile
     *   title: "&8Your Profile"
     *   size: 54
     *
     * pages:
     *   profile_main:
     *     items: ...
     *
     * tabs: (optional)
     */
    public static MenuDefinition fromYaml(ConfigurationSection root) {

        ConfigurationSection menuSection = root.getConfigurationSection("menu");
        if (menuSection == null) {
            throw new IllegalStateException("Missing 'menu' section");
        }

        String id = require(menuSection, "id");
        String title = require(menuSection, "title");
        int size = menuSection.getInt("size");

        if (size % 9 != 0 || size < 9 || size > 54) {
            throw new IllegalStateException("Invalid menu size for menu " + id);
        }

        Map<String, MenuPageDefinition> pages =
                MenuPageDefinition.parse(root.getConfigurationSection("pages"));

        if (pages.isEmpty()) {
            throw new IllegalStateException("Menu " + id + " has no pages");
        }

        Map<String, MenuTabDefinition> tabs =
                MenuTabDefinition.parse(root.getConfigurationSection("tabs"));

        return new MenuDefinition(id, title, size, pages, tabs);
    }

    private static String require(ConfigurationSection section, String key) {
        if (!section.contains(key)) {
            throw new IllegalStateException(
                    "Missing required key '" + key + "' in section '" + section.getName() + "'"
            );
        }
        return section.getString(key);
    }
}
