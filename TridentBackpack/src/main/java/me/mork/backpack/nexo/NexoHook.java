package me.mork.backpack.nexo;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import com.nexomc.nexo.api.NexoItems;

public final class NexoHook {

    private static boolean enabled;
    private static boolean initialized;

    private NexoHook() {}

    /**
     * Initializes the Nexo hook.
     * Safe to call multiple times.
     */
    public static void init() {
        Plugin nexo = Bukkit.getPluginManager().getPlugin("Nexo");
        enabled = nexo != null && nexo.isEnabled();
        initialized = true;
    }

    /**
     * Returns whether Nexo is available.
     * Lazily initializes if needed.
     */
    public static boolean isEnabled() {
        if (!initialized) {
            init();
        }
        return enabled;
    }

    /**
     * Attempts to create a Nexo item by key.
     *
     * @param key Nexo item id
     * @return ItemStack or null if unavailable
     */
    public static ItemStack createItem(String key) {

        if (!isEnabled()) {
            return null;
        }

        if (key == null || key.isBlank()) {
            return null;
        }

        // allow config-friendly "none" / "null"
        if (key.equalsIgnoreCase("none")
                || key.equalsIgnoreCase("null")) {
            return null;
        }

        try {
            return com.nexomc.nexo.api.NexoItems
                    .itemFromId(key)
                    .build();
        } catch (Throwable ignored) {
            // Silent fail by design (fallback to vanilla)
            return null;
        }
    }
}
