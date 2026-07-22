package com.trident.lands.service;

import org.bukkit.entity.Player;

public final class PermissionService {

    public int resolveChunkLimit(Player player, int defaultValue) {
        int resolved = defaultValue;
        for (int value = 1; value <= 10000; value++) {
            if (player.hasPermission("tridentlands.limit.chunks." + value)) {
                resolved = Math.max(resolved, value);
            }
        }
        return resolved;
    }

    public int resolveClaimLimit(Player player, int defaultValue) {
        int resolved = defaultValue;
        for (int value = 1; value <= 1000; value++) {
            if (player.hasPermission("tridentlands.limit.claims." + value)) {
                resolved = Math.max(resolved, value);
            }
        }
        return resolved;
    }
}
