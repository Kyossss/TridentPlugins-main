package com.trident.lands.listener;

import com.trident.lands.claim.Claim;
import com.trident.lands.service.ClaimManager;
import com.trident.lands.service.ProtectionService;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public final class AdminInspectListener implements Listener {

    private final ClaimManager claimManager;
    private final ProtectionService protectionService;

    public AdminInspectListener(ClaimManager claimManager, ProtectionService protectionService) {
        this.claimManager = claimManager;
        this.protectionService = protectionService;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInspect(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null || event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!protectionService.isInspecting(event.getPlayer())) {
            return;
        }
        Claim claim = claimManager.getClaimAt(event.getClickedBlock().getLocation()).orElse(null);
        if (claim == null) {
            event.getPlayer().sendRichMessage("<gray>No claim in this chunk.");
            return;
        }
        String owner = Bukkit.getOfflinePlayer(claim.ownerUUID()).getName();
        event.getPlayer().sendRichMessage("<yellow>Claim Info:");
        event.getPlayer().sendRichMessage("<gray>ID: <white>" + claim.claimId());
        event.getPlayer().sendRichMessage("<gray>Owner: <white>" + (owner == null ? "Unknown" : owner));
        event.getPlayer().sendRichMessage("<gray>Type: <white>" + claim.claimType().name());
        event.getPlayer().sendRichMessage("<gray>Size: <white>1 chunk");
    }
}
