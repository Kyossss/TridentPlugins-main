package com.trident.lands.gui;

import java.util.Map;

public record MenuDefinition(
        String id,
        String title,
        int size,
        Map<String, MenuItemDefinition> items
) {
}
