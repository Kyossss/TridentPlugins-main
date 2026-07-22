package me.mork.backpack.listener;

import me.mork.backpack.gui.BackpackGuiHolder;
import me.mork.backpack.page.BackpackPageController;
import me.mork.backpack.profile.BackpackProfileKeys;
import me.mork.backpack.profile.ProfileDataAccess;
import me.mork.backpack.state.BackpackStorageState;
import me.mork.backpack.ui.BackpackContext;
import me.mork.backpack.ui.BackpackProgressClickHandler;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class BackpackInventoryListener implements Listener {

    private static final int STORAGE_END = 44;

    private static final int PREV_START = 45;
    private static final int PREV_END = 46;

    private static final int PROGRESS_START = 47;
    private static final int PROGRESS_END = 51;

    private static final int NEXT_START = 52;
    private static final int NEXT_END = 53;

    private final BackpackPageController pageController;
    private final TridentCoreApi core;

    public BackpackInventoryListener(
            BackpackPageController pageController,
            TridentCoreApi core
    ) {
        this.pageController = pageController;
        this.core = core;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {

        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (!(e.getView().getTopInventory().getHolder() instanceof BackpackGuiHolder holder)) return;

        BackpackContext context = holder.getContext();
        int slot = e.getRawSlot();
        int topSize = e.getView().getTopInventory().getSize();

    /* =========================
       TOP INVENTORY
       ========================= */
        if (slot < topSize) {

            /* STORAGE (0–44) */
            if (slot <= STORAGE_END) {

                int unlockedSlots = context.unlockedRows() * 9;

                // ❌ Locked storage slot
                if (slot >= unlockedSlots) {
                    e.setCancelled(true);
                    return;
                }

                // ✅ Real storage
                e.setCancelled(false);
                return;
            }

            /* PROGRESS BAR (47–51) */
            if (slot >= PROGRESS_START && slot <= PROGRESS_END) {

                e.setCancelled(true);

                // Right-click = cancel arm
                if (e.getClick() == ClickType.RIGHT) {
                    if (context.isUnlockArmed()) {
                        context.clearUnlockArm();
                        context.refresh(player);
                    }
                    return;
                }

                player.playSound(
                        player.getLocation(),
                        Sound.UI_BUTTON_CLICK,
                        0.6f,
                        0.8f
                );

                BackpackProgressClickHandler.handleClick(
                        player,
                        e.getView().getTopInventory(),
                        context
                );
                return;
            }

            /* NEXT PAGE (52–53) */
            if (slot >= NEXT_START && slot <= NEXT_END) {
                e.setCancelled(true);
                saveCurrentPage(player, context, e.getView().getTopInventory());
                pageController.nextPage(player, context.page());
                return;
            }

            /* PREVIOUS PAGE (45–46) */
            if (slot >= PREV_START && slot <= PREV_END) {
                e.setCancelled(true);
                saveCurrentPage(player, context, e.getView().getTopInventory());
                pageController.previousPage(player, context.page());
                return;
            }

            /* ALL OTHER UI SLOTS */
            e.setCancelled(true);
            return;
        }

    /* =========================
       BOTTOM INVENTORY
       ========================= */
        e.setCancelled(false);
    }

    private void saveCurrentPage(
            Player player,
            BackpackContext context,
            Inventory inventory
    ) {
        TridentProfile profile =
                core.getProfileLookup()
                        .getProfile(player.getUniqueId());
        if (profile == null) {
            return;
        }

        BackpackStorageState storage =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.STORAGE_STATE,
                        BackpackStorageState.class
                );

        if (storage == null) {
            storage = new BackpackStorageState();
            ProfileDataAccess.put(
                    profile,
                    BackpackProfileKeys.STORAGE_STATE,
                    storage
            );
        }

        ItemStack[] contents = new ItemStack[45];
        for (int i = 0; i < 45; i++) {
            contents[i] = inventory.getItem(i);
        }

        storage.setPage(context.page(), contents);
        if (context.config().isDebugStorage()) {
            int nonNull = 0;
            for (ItemStack item : storage.getPage(context.page())) {
                if (item != null) {
                    nonNull++;
                }
            }
            context.plugin().getLogger().info(
                    "[BackpackStorage] save page=" + context.page()
                            + " items=" + nonNull
            );
        }
    }
}

