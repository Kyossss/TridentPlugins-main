package com.trident.lands.listener;

import com.trident.lands.service.ClaimManager;
import com.trident.lands.config.LandsConfig;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public final class AutoClaimListener implements Listener {

    private final ClaimManager claimManager;
    private volatile LandsConfig config;

    public AutoClaimListener(ClaimManager claimManager, LandsConfig config) {
        this.claimManager = claimManager;
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null || event.getFrom().getChunk().equals(event.getTo().getChunk())) {
            return;
        }
        if (!config.claims().autoClaimEnabled()) {
            return;
        }
        if (!event.getPlayer().hasPermission("tridentlands.autoclaim")) {
            return;
        }
        if (claimManager.getClaimAt(event.getTo()).isPresent()) {
            return;
        }
        claimManager.createClaim(event.getPlayer(), event.getTo().getChunk())
                .exceptionally(ex -> null);
    }
}
