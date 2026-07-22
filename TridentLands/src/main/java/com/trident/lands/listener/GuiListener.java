package com.trident.lands.listener;

import com.trident.lands.gui.GuiSessionRegistry;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

import java.util.function.Consumer;

public final class GuiListener implements Listener {

    private final GuiSessionRegistry sessionRegistry;

    public GuiListener(GuiSessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Consumer<Player> handler = sessionRegistry.getHandler(player, event.getSlot());
        if (handler == null) {
            return;
        }
        event.setCancelled(true);
        handler.accept(player);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            sessionRegistry.remove(player);
        }
    }
}
