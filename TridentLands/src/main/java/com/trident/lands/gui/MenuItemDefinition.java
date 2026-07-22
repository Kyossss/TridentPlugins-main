package com.trident.lands.gui;

import org.bukkit.Material;

import java.util.List;

public record MenuItemDefinition(
        String key,
        int slot,
        Material material,
        String name,
        List<String> lore,
        Integer customModelData
) {
}
