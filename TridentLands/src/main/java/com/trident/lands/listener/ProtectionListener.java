package com.trident.lands.listener;

import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimFlag;
import com.trident.lands.config.LandsConfig;
import com.trident.lands.service.ClaimFlagService;
import com.trident.lands.service.ClaimLogService;
import com.trident.lands.service.ClaimManager;
import com.trident.lands.service.ProtectionService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public final class ProtectionListener implements Listener {

    private final ClaimManager claimManager;
    private final ProtectionService protectionService;
    private final ClaimFlagService flagService;
    private final ClaimLogService logService;
    private volatile LandsConfig config;

    public ProtectionListener(
            ClaimManager claimManager,
            ProtectionService protectionService,
            ClaimFlagService flagService,
            ClaimLogService logService,
            LandsConfig config
    ) {
        this.claimManager = claimManager;
        this.protectionService = protectionService;
        this.flagService = flagService;
        this.logService = logService;
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!config.protection().blockBreak()) {
            return;
        }
        protect(event.getPlayer(), event.getBlock().getLocation(), "You cannot break blocks here.", true, event, "BLOCK_BREAK");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!config.protection().blockPlace()) {
            return;
        }
        protect(event.getPlayer(), event.getBlock().getLocation(), "You cannot place blocks here.", true, event, "BLOCK_PLACE");
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null || event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        String name = event.getClickedBlock().getType().name();
        boolean isContainer = name.contains("CHEST") || name.contains("BARREL") || name.contains("SHULKER");
        boolean isDoor = name.contains("DOOR") || name.contains("TRAPDOOR");

        if (isContainer && config.protection().containerAccess()) {
            protect(event.getPlayer(), event.getClickedBlock().getLocation(), "You cannot open containers here.", false, event, "CONTAINER_ACCESS");
            return;
        }
        if (isDoor && config.protection().doorUse()) {
            protect(event.getPlayer(), event.getClickedBlock().getLocation(), "You cannot use doors here.", false, event, "DOOR_USE");
            return;
        }
        if (config.protection().redstoneUse() && (name.contains("BUTTON") || name.contains("LEVER"))) {
            protect(event.getPlayer(), event.getClickedBlock().getLocation(), "You cannot use redstone here.", false, event, "REDSTONE_USE");
        }
    }

    private void protect(Player player, org.bukkit.Location location, String message, boolean buildOnly, org.bukkit.event.Cancellable event, String action) {
        if (protectionService.isBypassing(player)) {
            return;
        }
        Claim claim = claimManager.getClaimAt(location).orElse(null);
        if (claim == null) {
            return;
        }
        if (action.equals("CONTAINER_ACCESS") && !flagService.getFlag(claim, ClaimFlag.ALLOW_CHEST_ACCESS)) {
            event.setCancelled(true);
            player.sendRichMessage("<red>Chest access is disabled in this claim.");
            return;
        }
        if (action.equals("REDSTONE_USE") && !flagService.getFlag(claim, ClaimFlag.ALLOW_REDSTONE)) {
            event.setCancelled(true);
            player.sendRichMessage("<red>Redstone use is disabled in this claim.");
            return;
        }
        boolean allowed = buildOnly
                ? claimManager.canBuild(player.getUniqueId(), claim)
                : claimManager.canAccess(player.getUniqueId(), claim);
        if (!allowed) {
            event.setCancelled(true);
            player.sendRichMessage("<red>" + message);
            return;
        }
        logService.log(claim, player, action, location);
    }
}
