package me.mork.trident.showcase.nexo;

import com.nexomc.nexo.api.NexoItems;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public final class NexoUtil {

    private static boolean enabled;
    private static boolean initialized;

    private NexoUtil() {}

    public static void init() {
        Plugin nexo = Bukkit.getPluginManager().getPlugin("Nexo");
        enabled = nexo != null && nexo.isEnabled();
        initialized = true;
    }

    public static boolean isEnabled() {
        if (!initialized) {
            init();
        }
        return enabled;
    }

    public static boolean isValidId(String nexoId) {
        return createItem(nexoId) != null;
    }

    public static ItemStack createItem(String nexoId) {
        if (!isEnabled() || nexoId == null || nexoId.isBlank()) {
            return null;
        }
        try {
            return NexoItems.itemFromId(nexoId).build();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
