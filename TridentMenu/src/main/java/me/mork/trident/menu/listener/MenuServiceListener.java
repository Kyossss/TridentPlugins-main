package me.mork.trident.menu.listener;

import me.mork.trident.menu.TridentMenu;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.event.server.ServiceRegisterEvent;

public final class MenuServiceListener implements Listener {

    @EventHandler
    public void onServiceRegister(ServiceRegisterEvent event) {
        TridentMenu.get().refreshServices();
    }

    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        String pluginName = event.getPlugin().getName();
        if ("TridentRanks".equals(pluginName) || "TridentBackpack".equals(pluginName)) {
            TridentMenu.get().refreshServices();
        }
    }
}
