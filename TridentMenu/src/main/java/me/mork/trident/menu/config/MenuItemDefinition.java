package me.mork.trident.menu.config;

import me.mork.trident.menu.action.MenuAction;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record MenuItemDefinition(
        String id,
        Integer slot,              // nullable
        List<Integer> slots,       // multi-slot support
        MenuIcon icon,
        String name,
        List<String> lore,
        MenuAction action
) {

    public boolean isMultiSlot() {
        return slots != null && !slots.isEmpty();
    }

    public static Map<String, MenuItemDefinition> parse(ConfigurationSection section) {
        Map<String, MenuItemDefinition> items = new LinkedHashMap<>();
        if (section == null) return items;

        for (String key : section.getKeys(false)) {
            ConfigurationSection item = section.getConfigurationSection(key);
            if (item == null) continue;

            Integer slot = item.contains("slot") ? item.getInt("slot") : null;
            List<Integer> slots = item.contains("slots")
                    ? item.getIntegerList("slots")
                    : Collections.emptyList();

            if (slot == null && slots.isEmpty()) {
                throw new IllegalStateException(
                        "Menu item '" + key + "' must define either 'slot' or 'slots'"
                );
            }

            Object rawIcon = item.get("icon");

            MenuIcon icon;

            if (rawIcon instanceof String s) {
                // 1️⃣ Try vanilla material first
                Material mat = Material.matchMaterial(s);
                if (mat != null) {
                    icon = MenuIcon.vanilla(mat, null);
                } else {
                    // 2️⃣ Otherwise treat as Nexo ID
                    icon = MenuIcon.nexo(s);
                }
            }
            else if (rawIcon instanceof ConfigurationSection cs) {
                icon = MenuIcon.from(cs);
            }
            else {
                icon = MenuIcon.empty();
            }

            String name = item.getString("name", "");
            List<String> lore = item.getStringList("lore");
            MenuAction action = MenuAction.from(item.getConfigurationSection("action"));

            items.put(
                    key,
                    new MenuItemDefinition(
                            key,
                            slot,
                            slots,
                            icon,
                            name,
                            lore,
                            action
                    )
            );
        }
        return items;
    }
}
