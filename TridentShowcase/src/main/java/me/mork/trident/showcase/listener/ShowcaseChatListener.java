package me.mork.trident.showcase.listener;

import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.config.ShowcaseConfig;
import me.mork.trident.showcase.model.CatalogItem;
import me.mork.trident.showcase.storage.ShowcaseStorage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public final class ShowcaseChatListener implements Listener {

    private final TridentShowcase plugin;

    public ShowcaseChatListener(TridentShowcase plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String key = plugin.takePendingRename(player.getUniqueId());
        if (key == null) {
            return;
        }
        event.setCancelled(true);
        String msg = event.getMessage();
        ShowcaseStorage storage = plugin.storage();
        ShowcaseConfig cfg = plugin.showcaseConfig();
        Bukkit.getScheduler().runTask(plugin, () -> {
            CatalogItem cat = storage.catalog(key);
            if (cat == null) {
                return;
            }
            cat.setDisplayName(msg);
            storage.putCatalog(cat);
            plugin.manager().refreshStandItem(cat.key());
            player.sendMessage(cfg.prefixed(net.kyori.adventure.text.Component.text("Name updated.", net.kyori.adventure.text.format.NamedTextColor.GREEN)));
        });
    }
}
