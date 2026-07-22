package com.trident.lands.listener;

import com.trident.lands.service.AntiGriefService;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public final class AntiGriefListener implements Listener {

    private final AntiGriefService antiGriefService;

    public AntiGriefListener(AntiGriefService antiGriefService) {
        this.antiGriefService = antiGriefService;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        antiGriefService.record(event.getPlayer(), event.getBlock().getLocation(), "BLOCK_BREAK");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (event.getBlockPlaced().getType() == Material.TNT) {
            antiGriefService.record(event.getPlayer(), event.getBlockPlaced().getLocation(), "TNT");
        }
        if (event.getBlockPlaced().getType() == Material.LAVA || event.getBlockPlaced().getType() == Material.LAVA_CAULDRON) {
            antiGriefService.record(event.getPlayer(), event.getBlockPlaced().getLocation(), "LAVA");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) {
            return;
        }
        String type = event.getClickedBlock().getType().name();
        if (type.contains("CHEST") || type.contains("BARREL") || type.contains("SHULKER")) {
            antiGriefService.record(event.getPlayer(), event.getClickedBlock().getLocation(), "CONTAINER");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        if (event.getLocation().getWorld() == null || event.getEntity() == null) {
            return;
        }
        event.getLocation().getWorld().getPlayers().stream()
                .filter(p -> p.hasPermission("tridentlands.admin"))
                .forEach(p -> p.sendRichMessage("<red>[AntiGrief] Explosion detected at " + event.getLocation().getBlockX() + ", " + event.getLocation().getBlockY() + ", " + event.getLocation().getBlockZ()));
    }
}
