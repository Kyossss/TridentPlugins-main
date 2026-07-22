package me.mork.trident.showcase.listener;

import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.gui.ShowcaseMenus;
import me.mork.trident.showcase.model.PlacedShowcase;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;

public final class ShowcaseEntityListener implements Listener {

    private final TridentShowcase plugin;

    public ShowcaseEntityListener(TridentShowcase plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractAt(PlayerInteractAtEntityEvent event) {
        Player player = event.getPlayer();
        PlacedShowcase ps = plugin.manager().resolveByEntity(event.getRightClicked());
        if (ps == null) {
            return;
        }
        event.setCancelled(true);
        ShowcaseMenus.openPurchase(player, plugin, ps.placementId(), ps.catalogKey());
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (plugin.manager().resolveByEntity(event.getEntity()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        PlacedShowcase ps = plugin.manager().resolveByEntity(event.getEntity());
        if (ps == null) {
            return;
        }
        event.getDrops().clear();
        event.setDroppedExp(0);
        plugin.manager().removePlaced(ps.placementId(), true);
    }
}
