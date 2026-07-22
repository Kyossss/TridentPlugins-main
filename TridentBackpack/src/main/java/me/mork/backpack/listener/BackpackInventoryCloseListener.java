package me.mork.backpack.listener;

import me.mork.backpack.gui.BackpackGuiHolder;
import me.mork.backpack.profile.BackpackProfileKeys;
import me.mork.backpack.profile.ProfileDataAccess;
import me.mork.backpack.state.BackpackStorageState;
import me.mork.backpack.ui.BackpackContext;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

public class BackpackInventoryCloseListener implements Listener {

    private final TridentCoreApi core;

    public BackpackInventoryCloseListener(TridentCoreApi core) {
        this.core = Objects.requireNonNull(core, "core");
    }

    @EventHandler
    public void onBackpackClose(InventoryCloseEvent e) {

        if (!(e.getPlayer() instanceof Player player)) return;
        if (!(e.getInventory().getHolder() instanceof BackpackGuiHolder holder)) return;

        BackpackContext context = holder.getContext();
        ItemStack[] contents = new ItemStack[45];
        for (int i = 0; i < 45; i++) {
            contents[i] = e.getInventory().getItem(i);
        }

        context.plugin().getServer().getScheduler().runTask(
                context.plugin(),
                () -> {
                    if (!player.isOnline()) {
                        return;
                    }

                    if (player.getOpenInventory()
                            .getTopInventory()
                            .getHolder() instanceof BackpackGuiHolder) {
                        return;
                    }

                    TridentProfile profile = core.getProfileLookup()
                            .getProfile(player.getUniqueId());
                    if (profile == null) return;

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
        );
    }
}
