package me.mork.trident.showcase.listener;

import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.model.CatalogItem;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class ShowcaseNexoListener implements Listener {

    private final TridentShowcase plugin;

    public ShowcaseNexoListener(TridentShowcase plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onNexoItemsLoaded(NexoItemsLoadedEvent event) {
        for (CatalogItem cat : plugin.storage().catalogList()) {
            plugin.manager().refreshStandItem(cat.key());
        }
    }
}
