package com.trident.lands.listener;

import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimFlag;
import com.trident.lands.service.ClaimFlagService;
import com.trident.lands.service.ClaimManager;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;

public final class ClaimFlagListener implements Listener {

    private final ClaimManager claimManager;
    private final ClaimFlagService flagService;

    public ClaimFlagListener(ClaimManager claimManager, ClaimFlagService flagService) {
        this.claimManager = claimManager;
        this.flagService = flagService;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPvp(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim) || !(event.getDamager() instanceof Player attacker)) {
            return;
        }
        Claim claim = claimManager.getClaimAt(victim.getLocation()).orElse(null);
        if (claim == null) {
            return;
        }
        if (!flagService.getFlag(claim, ClaimFlag.ALLOW_PVP)) {
            event.setCancelled(true);
            attacker.sendRichMessage("<red>PVP is disabled in this claim.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobSpawn(CreatureSpawnEvent event) {
        if (event.getEntityType() == EntityType.PLAYER) {
            return;
        }
        Claim claim = claimManager.getClaimAt(event.getLocation()).orElse(null);
        if (claim != null && !flagService.getFlag(claim, ClaimFlag.ALLOW_MOB_SPAWN)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFireSpread(BlockSpreadEvent event) {
        Claim claim = claimManager.getClaimAt(event.getBlock().getLocation()).orElse(null);
        if (claim != null && !flagService.getFlag(claim, ClaimFlag.ALLOW_FIRE_SPREAD)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplosion(EntityExplodeEvent event) {
        Claim claim = claimManager.getClaimAt(event.getLocation()).orElse(null);
        if (claim != null && !flagService.getFlag(claim, ClaimFlag.ALLOW_EXPLOSIONS)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Claim claim = claimManager.getClaimAt(event.getEntity().getLocation()).orElse(null);
        if (claim != null && !flagService.getFlag(claim, ClaimFlag.ALLOW_ITEM_PICKUP)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onVillagerTrade(PlayerInteractEntityEvent event) {
        if (event.getRightClicked().getType() != EntityType.VILLAGER) {
            return;
        }
        Claim claim = claimManager.getClaimAt(event.getRightClicked().getLocation()).orElse(null);
        if (claim != null && !flagService.getFlag(claim, ClaimFlag.ALLOW_VILLAGER_TRADING)) {
            event.setCancelled(true);
            event.getPlayer().sendRichMessage("<red>Villager trading is disabled in this claim.");
        }
    }
}
