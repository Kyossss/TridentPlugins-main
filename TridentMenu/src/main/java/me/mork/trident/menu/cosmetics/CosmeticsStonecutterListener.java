package me.mork.trident.menu.cosmetics;

import me.mork.trident.menu.TridentMenu;
import com.destroystokyo.paper.event.inventory.PrepareResultEvent;
import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import io.papermc.paper.event.player.PlayerStonecutterRecipeSelectEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public final class CosmeticsStonecutterListener implements Listener {

    @EventHandler
    public void onNexoItemsLoaded(NexoItemsLoadedEvent event) {
        CosmeticsWrapService wraps = TridentMenu.get().cosmeticsWraps();
        if (wraps != null) {
            wraps.reloadRecipes();
            TridentMenu.get().getLogger().warning("[TridentMenu][CosmeticsDebug] nexo_loaded -> cosmetics recipes reloaded");
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!isCosmeticsStonecutter(player, event.getView().getTitle(), top)) {
            return;
        }

        CosmeticsWrapService wraps = top.getHolder() instanceof CosmeticsStonecutterHolder h
                ? h.wraps()
                : TridentMenu.get().cosmeticsWraps();
        if (wraps == null) return;

        int rawSlot = event.getRawSlot();
        TridentMenu.get().getLogger().warning(
                "[TridentMenu][CosmeticsDebug] listener_click rawSlot=" + rawSlot
                        + " topSize=" + top.getSize()
                        + " clickedIsTop=" + (event.getClickedInventory() == top)
                        + " player=" + player.getName()
        );
        if (rawSlot == 1) {
            event.setCancelled(true);
            wraps.handleResultClick(player, top, event.getCurrentItem());
            return;
        }

        if (rawSlot == 0) {
            Bukkit.getScheduler().runTaskLater(
                    me.mork.trident.menu.TridentMenu.get(),
                    () -> wraps.handleInputChanged(player, top),
                    1L
            );
            return;
        }

        if (rawSlot >= 2) {
            wraps.handleRecipeSelection(player, top, event.getCurrentItem());
            wraps.handleRecipeSelectionFromView(player, event.getView());
            Bukkit.getScheduler().runTaskLater(
                    TridentMenu.get(),
                    () -> wraps.handleRecipeSelectionFromView(player, event.getView()),
                    1L
            );
        }
    }

    @EventHandler
    public void onRecipeSelect(PlayerStonecutterRecipeSelectEvent event) {
        Player player = event.getPlayer();
        Inventory top = event.getStonecutterInventory();
        if (!isCosmeticsStonecutter(player, player.getOpenInventory().getTitle(), top)) {
            return;
        }

        CosmeticsWrapService wraps = top.getHolder() instanceof CosmeticsStonecutterHolder h
                ? h.wraps()
                : TridentMenu.get().cosmeticsWraps();
        if (wraps == null) return;

        TridentMenu.get().getLogger().warning(
                "[TridentMenu][CosmeticsDebug] recipe_select_event key=" + event.getStonecuttingRecipe().getKey() + " player=" + player.getName()
        );
        wraps.handleRecipeSelectionByKey(player, top, event.getStonecuttingRecipe().getKey());
        Bukkit.getScheduler().runTaskLater(
                TridentMenu.get(),
                () -> wraps.handleRecipeSelectionFromView(player, player.getOpenInventory()),
                1L
        );
    }

    @EventHandler
    public void onPrepareResult(PrepareResultEvent event) {
        Inventory top = event.getInventory();
        if (!(event.getView().getPlayer() instanceof Player player)) {
            return;
        }
        if (!isCosmeticsStonecutter(player, event.getView().getTitle(), top)) {
            return;
        }

        CosmeticsWrapService wraps = top.getHolder() instanceof CosmeticsStonecutterHolder h
                ? h.wraps()
                : TridentMenu.get().cosmeticsWraps();
        if (wraps == null) return;

        wraps.handlePreparedResult(player, event.getView(), event.getResult());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!isCosmeticsStonecutter(player, event.getView().getTitle(), top)) {
            return;
        }

        if (event.getRawSlots().contains(1)) {
            event.setCancelled(true);
        }

        if (event.getRawSlots().contains(0)) {
            Bukkit.getScheduler().runTaskLater(
                    me.mork.trident.menu.TridentMenu.get(),
                    () -> {
                        if (top.getHolder() instanceof CosmeticsStonecutterHolder holder) {
                            holder.wraps().handleInputChanged(player, top);
                        } else if (TridentMenu.get().cosmeticsWraps() != null) {
                            TridentMenu.get().cosmeticsWraps().handleInputChanged(player, top);
                        }
                    },
                    1L
            );
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        Inventory top = event.getInventory();
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (!isCosmeticsStonecutter(player, event.getView().getTitle(), top)) {
            return;
        }
        if (TridentMenu.get().cosmeticsWraps() != null) {
            TridentMenu.get().cosmeticsWraps().closeStonecutter(player);
        }

        ItemStack input = top.getItem(0);
        if (input == null || input.getType().isAir()) {
            return;
        }

        top.setItem(0, null);
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(input);
        if (!leftovers.isEmpty()) {
            leftovers.values().forEach(item ->
                    player.getWorld().dropItemNaturally(player.getLocation(), item)
            );
        }
    }

    private boolean isCosmeticsStonecutter(Player player, String title, Inventory top) {
        CosmeticsWrapService wraps = TridentMenu.get().cosmeticsWraps();
        return wraps != null && wraps.isCosmeticsStonecutter(player, top, title);
    }
}
