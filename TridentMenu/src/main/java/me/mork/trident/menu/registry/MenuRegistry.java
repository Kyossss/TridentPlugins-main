package me.mork.trident.menu.registry;

import me.mork.trident.menu.config.MenuDefinition;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class MenuRegistry {

    private final Map<String, MenuDefinition> menus = new HashMap<>();

    /**
     * Register a menu definition.
     * Throws if ID already exists.
     */
    public void register(MenuDefinition menu) {
        String id = menu.id();

        if (menus.containsKey(id)) {
            throw new IllegalStateException(
                    "Duplicate menu id detected: '" + id + "'"
            );
        }

        menus.put(id, menu);
    }

    /**
     * Get a menu by id.
     */
    public MenuDefinition get(String id) {
        return menus.get(id);
    }
    public void clear() {
        menus.clear();
    }

    /**
     * Check if a menu exists.
     */
    public boolean exists(String id) {
        return menus.containsKey(id);
    }

    public Collection<MenuDefinition> all() {
        return Collections.unmodifiableCollection(menus.values());
    }
}

