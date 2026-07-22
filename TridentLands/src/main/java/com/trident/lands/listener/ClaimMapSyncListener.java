package com.trident.lands.listener;

import com.trident.lands.claim.event.ClaimCreateEvent;
import com.trident.lands.claim.event.ClaimDeleteEvent;
import com.trident.lands.map.MapIntegrationService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class ClaimMapSyncListener implements Listener {

    private final MapIntegrationService mapIntegrationService;

    public ClaimMapSyncListener(MapIntegrationService mapIntegrationService) {
        this.mapIntegrationService = mapIntegrationService;
    }

    @EventHandler
    public void onCreate(ClaimCreateEvent event) {
        mapIntegrationService.updateClaimMarker(event.claim());
    }

    @EventHandler
    public void onDelete(ClaimDeleteEvent event) {
        mapIntegrationService.deleteClaimMarker(event.claim());
    }
}
