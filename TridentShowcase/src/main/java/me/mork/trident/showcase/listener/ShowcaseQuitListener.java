package me.mork.trident.showcase.listener;

import me.mork.trident.showcase.TridentShowcase;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class ShowcaseQuitListener implements Listener {

    private final TridentShowcase plugin;

    public ShowcaseQuitListener(TridentShowcase plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.clearPendingFor(event.getPlayer().getUniqueId());
    }
}
