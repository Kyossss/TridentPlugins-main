package com.trident.lands.service;

import com.trident.lands.claim.Claim;
import com.trident.lands.config.LandsConfig;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClaimPowerService {

    private final JavaPlugin plugin;
    private final ClaimManager claimManager;
    private final Set<UUID> vulnerableClaims = ConcurrentHashMap.newKeySet();
    private volatile LandsConfig config;
    private BukkitTask task;

    public ClaimPowerService(JavaPlugin plugin, ClaimManager claimManager, LandsConfig config) {
        this.plugin = plugin;
        this.claimManager = claimManager;
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public void start() {
        stop();
        if (!config.power().enabled()) {
            return;
        }
        task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::recalculate, 20L * 60L, 20L * 60L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public boolean isVulnerable(Claim claim) {
        return vulnerableClaims.contains(claim.claimId());
    }

    private void recalculate() {
        vulnerableClaims.clear();
        List<Claim> claims = claimManager.allClaims();
        java.util.Map<UUID, Integer> claimsByOwner = new java.util.HashMap<>();
        for (Claim claim : claims) {
            claimsByOwner.merge(claim.ownerUUID(), 1, Integer::sum);
        }
        for (java.util.Map.Entry<UUID, Integer> entry : claimsByOwner.entrySet()) {
            OfflinePlayer owner = Bukkit.getOfflinePlayer(entry.getKey());
            int onlineMembers = owner.isOnline() ? 1 : 0;
            int power = onlineMembers * config.power().powerPerPlayer();
            int required = entry.getValue() * config.power().powerPerClaim();
            if (power >= required) {
                continue;
            }
            for (Claim claim : claims) {
                if (claim.ownerUUID().equals(entry.getKey())) {
                    vulnerableClaims.add(claim.claimId());
                }
            }
        }
    }
}
