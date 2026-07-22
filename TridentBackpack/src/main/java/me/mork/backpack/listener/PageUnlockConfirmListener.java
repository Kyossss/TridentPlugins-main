package me.mork.backpack.listener;

import me.mork.backpack.animation.TierUnlockAnimation;
import me.mork.backpack.page.BackpackPageController;
import me.mork.backpack.ui.BackpackContext;
import me.mork.backpack.ui.BackpackContextRegistry;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.Objects;

public class PageUnlockConfirmListener implements Listener {

    private final BackpackPageController pageController;

    public PageUnlockConfirmListener(BackpackPageController pageController) {
        this.pageController = Objects.requireNonNull(pageController);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {

        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (!e.getView().getTitle().startsWith("Unlock Page")) return;

        e.setCancelled(true);

        BackpackContext context =
                BackpackContextRegistry.get(player.getUniqueId());

        if (context == null) {
            player.closeInventory();
            return;
        }

        int slot = e.getRawSlot();

        // CONFIRM
        if (slot == 20) {

            if (!context.canUnlockNextPage(player)) {
                TierUnlockAnimation.blocked(player);
                player.closeInventory();
                return;
            }

            context.unlockNextPage(player);
            pageController.openPage(player, context.page() + 1);
            return;
        }

        // CANCEL
        if (slot == 24) {
            pageController.openPage(player, context.page());
        }
    }
}
