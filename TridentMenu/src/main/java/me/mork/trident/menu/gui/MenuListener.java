package me.mork.trident.menu.gui;

import me.mork.trident.menu.TridentMenu;
import me.mork.trident.menu.nexo.NexoIconResolver;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

public final class MenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof MenuHolder holder)) {
            return;
        }

        int raw = event.getRawSlot();
        int topSize = top.getSize();
        if (raw < 0 || raw >= topSize) {
            return;
        }

        event.setCancelled(true);

        TridentMenu tm = TridentMenu.get();
        if (tm != null && event.getWhoClicked() instanceof Player player) {
            ItemStack cur = event.getCursor();
            tm.menuDebug(
                    player,
                    "invClick rawSlot=" + raw + " topSize=" + topSize
                            + " invSlot=" + event.getSlot()
                            + " click=" + event.getClick()
                            + " cursor=" + (cur == null ? "null" : cur.getType().name())
            );
        }

        holder.session().handleClick(raw);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof MenuHolder holder)) return;

        // ✅ SAFE resolver access (avoids early-init NPE)
        NexoIconResolver resolver = TridentMenu.get().iconResolver();
        if (resolver != null) {
            resolver.unregisterSession(holder.session());
        }
    }
}
