package me.mork.trident.menu.registry;

import me.mork.trident.menu.action.MenuActionHandler;

import java.util.HashMap;
import java.util.Map;

public final class ActionRegistry {

    private final Map<String, MenuActionHandler> actions = new HashMap<>();

    /**
     * Register a callable menu action.
     *
     * key format: PluginName:methodName
     */
    public void register(String plugin, String method, MenuActionHandler handler) {
        String key = key(plugin, method);

        if (actions.containsKey(key)) {
            return; // prevent duplicate registration
        }

        actions.put(key, handler);
    }

    public MenuActionHandler get(String plugin, String method) {
        return actions.get(key(plugin, method));
    }

    public boolean exists(String plugin, String method) {
        return actions.containsKey(key(plugin, method));
    }

    /**
     * Clears all registered actions.
     * Used when external services (Backpack, Ranks) refresh.
     */
    public void clearExternal() {
        actions.clear();
    }

    private String key(String plugin, String method) {
        return plugin + ":" + method;
    }
}
