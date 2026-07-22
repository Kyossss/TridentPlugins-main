package me.mork.backpack.ui;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stores the active BackpackContext per player.
 *
 * This is required for:
 * - Progress bar clicks
 * - Tier unlock confirmation
 * - Page unlock confirmation
 */
public final class BackpackContextRegistry {

    private static final Map<UUID, BackpackContext> CONTEXTS =
            new ConcurrentHashMap<>();

    private BackpackContextRegistry() {}

    /**
     * Registers (or replaces) the active context for a player.
     */
    public static void register(UUID uuid, BackpackContext context) {
        if (uuid == null || context == null) return;
        CONTEXTS.put(uuid, context);
    }

    /**
     * Retrieves the active context for a player.
     */
    public static BackpackContext get(UUID uuid) {
        return uuid != null ? CONTEXTS.get(uuid) : null;
    }

    /**
     * Removes the active context for a player.
     * Call when closing backpack if needed.
     */
    public static void clear(UUID uuid) {
        if (uuid != null) {
            CONTEXTS.remove(uuid);
        }
    }

    /**
     * Clears all active contexts.
     * Useful on plugin disable.
     */
    public static void clearAll() {
        CONTEXTS.clear();
    }
}
