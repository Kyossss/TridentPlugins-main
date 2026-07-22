package com.trident.lands.service;

import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ProtectionService {

    private final Set<UUID> bypassPlayers = ConcurrentHashMap.newKeySet();
    private final Set<UUID> inspectorPlayers = ConcurrentHashMap.newKeySet();

    public boolean isBypassing(Player player) {
        return bypassPlayers.contains(player.getUniqueId()) || player.hasPermission("tridentlands.bypass");
    }

    public boolean toggleBypass(Player player) {
        UUID uuid = player.getUniqueId();
        if (bypassPlayers.contains(uuid)) {
            bypassPlayers.remove(uuid);
            return false;
        }
        bypassPlayers.add(uuid);
        return true;
    }

    public boolean toggleInspector(Player player) {
        UUID uuid = player.getUniqueId();
        if (inspectorPlayers.contains(uuid)) {
            inspectorPlayers.remove(uuid);
            return false;
        }
        inspectorPlayers.add(uuid);
        return true;
    }

    public boolean isInspecting(Player player) {
        return inspectorPlayers.contains(player.getUniqueId());
    }
}
