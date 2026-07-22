package me.mork.trident.menu.nexo;

import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import me.mork.trident.menu.config.MenuIcon;
import me.mork.trident.menu.gui.MenuSession;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Official Nexo API icon resolver.
 * Compatible with Nexo 1.18+ (compileOnly dependency).
 */
public final class NexoIconResolver implements Listener {

    private final Plugin plugin;

    private final Map<String, ItemStack> cache = new ConcurrentHashMap<>();
    private final Set<MenuSession> openSessions = ConcurrentHashMap.newKeySet();

    private volatile boolean nexoReady = false;

    public NexoIconResolver(Plugin plugin) {
        this.plugin = plugin;

        if (!Bukkit.getPluginManager().isPluginEnabled("Nexo")) {
            plugin.getLogger().warning("[TridentMenu] Nexo not installed. Icons will fallback.");
            return;
        }

        Bukkit.getPluginManager().registerEvents(this, plugin);

        // ✅ Handle case where Nexo already finished loading BEFORE we registered
        if (probeNexoReady()) {
            nexoReady = true;
            plugin.getLogger().info("[TridentMenu] Nexo already loaded. Icons ready.");
        } else {
            plugin.getLogger().info("[TridentMenu] Nexo detected. Waiting for items...");
        }
    }

    /* ---------------------------------------------------------------------- */
    /* Nexo lifecycle                                                         */
    /* ---------------------------------------------------------------------- */

    @EventHandler
    public void onNexoItemsLoaded(NexoItemsLoadedEvent event) {
        nexoReady = true;
        cache.clear();

        plugin.getLogger().info("[TridentMenu] Nexo items loaded. Refreshing open menus.");

        Bukkit.getScheduler().runTask(plugin, () -> {
            for (MenuSession session : openSessions) {
                session.refresh();
            }
        });
    }

    /* ---------------------------------------------------------------------- */
    /* Session tracking                                                       */
    /* ---------------------------------------------------------------------- */

    public void registerSession(MenuSession session) {
        openSessions.add(session);
    }

    public void unregisterSession(MenuSession session) {
        openSessions.remove(session);
    }

    /* ---------------------------------------------------------------------- */
    /* Icon resolution                                                        */
    /* ---------------------------------------------------------------------- */

    public ItemStack resolve(MenuIcon icon) {
        if (icon == null) {
            return new ItemStack(Material.BARRIER);
        }

        // 1️⃣ Nexo item
        if (icon.nexoId() != null && nexoReady) {
            ItemStack nexoItem = resolveNexo(icon.nexoId());
            if (nexoItem != null) {
                return nexoItem.clone();
            }
        }

        // 2️⃣ Vanilla fallback
        Material material = icon.material() != null
                ? icon.material()
                : Material.BARRIER;

        ItemStack stack = new ItemStack(material);

        if (icon.customModelData() != null) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setCustomModelData(icon.customModelData());
                stack.setItemMeta(meta);
            }
        }

        return stack;
    }

    /* ---------------------------------------------------------------------- */
    /* Internal                                                               */
    /* ---------------------------------------------------------------------- */

    private ItemStack resolveNexo(String nexoId) {
        ItemStack cached = cache.get(nexoId);
        if (cached != null) {
            return cached;
        }

        try {
            var nexoItem = NexoItems.itemFromId(nexoId);
            if (nexoItem == null) {
                plugin.getLogger().warning(
                        "[TridentMenu] Nexo item not found: " + nexoId
                );
                return null;
            }

            // ✅ CORRECT API USAGE
            ItemStack stack = nexoItem.build();
            cache.put(nexoId, stack);
            return stack;

        } catch (Throwable t) {
            plugin.getLogger().warning(
                    "[TridentMenu] Failed to resolve Nexo item: " + nexoId
            );
            return null;
        }
    }

    /**
     * Safely checks whether the Nexo item registry is already usable.
     */
    private boolean probeNexoReady() {
        try {
            NexoItems.itemFromId("__probe__");
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
