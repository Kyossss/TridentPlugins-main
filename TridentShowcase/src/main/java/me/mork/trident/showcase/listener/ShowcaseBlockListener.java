package me.mork.trident.showcase.listener;

import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.config.ShowcaseConfig;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public final class ShowcaseBlockListener implements Listener {

    private final TridentShowcase plugin;

    public ShowcaseBlockListener(TridentShowcase plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission("trident.showcase.admin")) {
            return;
        }
        String pending = plugin.takePendingPlacement(player.getUniqueId());
        if (pending == null) {
            return;
        }
        event.setCancelled(true);
        ShowcaseConfig cfg = plugin.showcaseConfig();
        Block block = event.getClickedBlock();
        if (block == null || block.getType().isAir()) {
            plugin.setPendingPlacement(player.getUniqueId(), pending);
            player.sendMessage(cfg.prefixed(cfg.message("no-block")));
            return;
        }
        if (plugin.manager().placeShowcase(block.getLocation(), pending)) {
            player.sendMessage(cfg.prefixed(cfg.message("placed")));
        } else {
            plugin.setPendingPlacement(player.getUniqueId(), pending);
            player.sendMessage(cfg.prefixed(cfg.message("catalog-missing")));
        }
    }
}
