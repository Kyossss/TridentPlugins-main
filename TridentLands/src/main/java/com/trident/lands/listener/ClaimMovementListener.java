package com.trident.lands.listener;

import com.trident.lands.api.ClaimService;
import com.trident.lands.claim.Claim;
import com.trident.lands.claim.event.PlayerEnterClaimEvent;
import com.trident.lands.claim.event.PlayerLeaveClaimEvent;
import com.trident.lands.config.LandsConfig;
import com.trident.lands.service.ClaimLogService;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClaimMovementListener implements Listener {

    private final ClaimService claimService;
    private final ClaimLogService logService;
    private final Map<UUID, Claim> lastClaim = new ConcurrentHashMap<>();
    private final LegacyComponentSerializer legacy = LegacyComponentSerializer.legacyAmpersand();
    private volatile LandsConfig config;

    public ClaimMovementListener(ClaimService claimService, ClaimLogService logService, LandsConfig config) {
        this.claimService = claimService;
        this.logService = logService;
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
        Player player = event.getPlayer();

        Optional<Claim> toClaim = claimService.getClaimAt(event.getTo());
        Claim previous = lastClaim.get(player.getUniqueId());

        if (previous != null && toClaim.isEmpty()) {
            Bukkit.getPluginManager().callEvent(new PlayerLeaveClaimEvent(player, previous));
            logService.log(previous, player, "PLAYER_EXIT", player.getLocation());
            sendLeaveMessage(player);
            lastClaim.remove(player.getUniqueId());
            return;
        }

        if (toClaim.isPresent() && (previous == null || !previous.claimId().equals(toClaim.get().claimId()))) {
            if (previous != null) {
                Bukkit.getPluginManager().callEvent(new PlayerLeaveClaimEvent(player, previous));
            }
            Claim current = toClaim.get();
            lastClaim.put(player.getUniqueId(), current);
            Bukkit.getPluginManager().callEvent(new PlayerEnterClaimEvent(player, current));
            logService.log(current, player, "PLAYER_ENTER", player.getLocation());
            sendEnterMessage(player, current);
        }
    }

    private void sendEnterMessage(Player player, Claim claim) {
        String owner = Bukkit.getOfflinePlayer(claim.ownerUUID()).getName();
        LandsConfig.MessageFormat enter = config.messages().enter();
        player.sendMessage(legacy.deserialize(enter.text()
                .replace("{owner}", owner == null ? "Unknown" : owner)
                .replace("{claim}", claim.name())));
        player.sendActionBar(legacy.deserialize(enter.actionbar()
                .replace("{owner}", owner == null ? "Unknown" : owner)
                .replace("{claim}", claim.name())));
    }

    private void sendLeaveMessage(Player player) {
        LandsConfig.MessageFormat leave = config.messages().leave();
        player.sendMessage(legacy.deserialize(leave.text()));
        player.sendActionBar(legacy.deserialize(leave.actionbar()));
    }
}
