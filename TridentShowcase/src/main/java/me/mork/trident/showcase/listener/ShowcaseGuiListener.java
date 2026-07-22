package me.mork.trident.showcase.listener;

import java.util.List;
import java.util.UUID;
import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.config.ShowcaseConfig;
import me.mork.trident.showcase.gui.ShowcaseMenuHolder;
import me.mork.trident.showcase.gui.ShowcaseMenus;
import me.mork.trident.showcase.model.CatalogItem;
import me.mork.trident.showcase.storage.ShowcaseStorage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;

public final class ShowcaseGuiListener implements Listener {

    private final TridentShowcase plugin;

    public ShowcaseGuiListener(TridentShowcase plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        InventoryHolder rawHolder = event.getView().getTopInventory().getHolder();
        if (!(rawHolder instanceof ShowcaseMenuHolder holder)) {
            return;
        }
        if (!holder.viewerId().equals(player.getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        int slot = event.getRawSlot();
        ShowcaseStorage storage = plugin.storage();
        ShowcaseConfig cfg = plugin.showcaseConfig();

        switch (holder.kind()) {
            case CATALOG_PICK -> handleCatalogPick(player, holder, storage, cfg, slot);
            case ADMIN_CATALOG -> handleAdminCatalog(player, holder, storage, cfg, slot);
            case ADMIN_EDIT -> handleAdminEdit(player, holder, storage, cfg, slot);
            case PURCHASE -> handlePurchase(player, holder, storage, cfg, slot);
            default -> {
            }
        }
    }

    private void handleCatalogPick(Player player, ShowcaseMenuHolder holder, ShowcaseStorage storage, ShowcaseConfig cfg, int slot) {
        if (slot < 0 || slot >= 28) {
            return;
        }
        List<CatalogItem> list = storage.catalogList();
        if (slot >= list.size()) {
            return;
        }
        CatalogItem cat = list.get(slot);
        player.closeInventory();
        plugin.setPendingPlacement(player.getUniqueId(), cat.key());
        player.sendMessage(cfg.prefixed(cfg.message("pending-placement")));
    }

    private void handleAdminCatalog(Player player, ShowcaseMenuHolder holder, ShowcaseStorage storage, ShowcaseConfig cfg, int slot) {
        List<CatalogItem> list = storage.catalogList();
        int page = holder.adminPage();
        if (slot == 45 && page > 0) {
            player.closeInventory();
            ShowcaseMenus.openAdminCatalog(player, plugin, page - 1);
            return;
        }
        if (slot == 49) {
            player.closeInventory();
            return;
        }
        if (slot == 53 && page * 28 + 28 < list.size()) {
            player.closeInventory();
            ShowcaseMenus.openAdminCatalog(player, plugin, page + 1);
            return;
        }
        if (slot >= 0 && slot < 28) {
            int idx = page * 28 + slot;
            if (idx < list.size()) {
                CatalogItem cat = list.get(idx);
                player.closeInventory();
                ShowcaseMenus.openAdminEdit(player, plugin, cat.key());
            }
        }
    }

    private void handleAdminEdit(Player player, ShowcaseMenuHolder holder, ShowcaseStorage storage, ShowcaseConfig cfg, int slot) {
        String key = holder.catalogKey();
        CatalogItem cat = storage.catalog(key);
        if (cat == null) {
            player.closeInventory();
            return;
        }
        if (slot != 26) {
            holder.setConfirmDelete(false);
        }
        switch (slot) {
            case 4 -> {
                player.closeInventory();
                plugin.setPendingRename(player.getUniqueId(), key);
                player.sendMessage(cfg.prefixed(Component.text("Type the new display name in chat.", NamedTextColor.YELLOW)));
            }
            case 10 -> adjustPrice(cat, -100, storage, plugin);
            case 11 -> adjustPrice(cat, -10, storage, plugin);
            case 12 -> adjustPrice(cat, 10, storage, plugin);
            case 13 -> adjustPrice(cat, 100, storage, plugin);
            case 15 -> adjustStock(cat, -10, storage, plugin);
            case 16 -> adjustStock(cat, -1, storage, plugin);
            case 17 -> adjustStock(cat, 1, storage, plugin);
            case 18 -> adjustStock(cat, 10, storage, plugin);
            case 22 -> {
                player.closeInventory();
                ShowcaseMenus.openAdminCatalog(player, plugin, holder.adminPage());
            }
            case 26 -> {
                if (holder.confirmDelete()) {
                    for (me.mork.trident.showcase.model.PlacedShowcase ps : new java.util.ArrayList<>(storage.showcasesForCatalog(key))) {
                        plugin.manager().removePlaced(ps.placementId(), true);
                    }
                    storage.removeCatalog(key);
                    player.closeInventory();
                    player.sendMessage(cfg.prefixed(cfg.message("removed-catalog")));
                } else {
                    holder.setConfirmDelete(true);
                    CatalogItem fresh = storage.catalog(key);
                    if (fresh != null) {
                        ShowcaseMenus.fillEdit(plugin, player.getOpenInventory().getTopInventory(), holder, fresh);
                    }
                }
            }
            default -> {
            }
        }
        if (slot != 22 && slot != 4 && slot != 26
                && player.getOpenInventory().getTopInventory().getHolder() == holder) {
            CatalogItem fresh = storage.catalog(key);
            if (fresh != null) {
                ShowcaseMenus.fillEdit(plugin, player.getOpenInventory().getTopInventory(), holder, fresh);
            }
        }
    }

    private void adjustPrice(CatalogItem cat, long delta, ShowcaseStorage storage, TridentShowcase plugin) {
        cat.setPrice(cat.price() + delta);
        storage.putCatalog(cat);
        plugin.manager().refreshStandItem(cat.key());
    }

    private void adjustStock(CatalogItem cat, int delta, ShowcaseStorage storage, TridentShowcase plugin) {
        if (cat.unlimitedStock()) {
            if (delta <= 0) {
                return;
            }
            cat.setStock(Math.max(0, delta));
        } else {
            cat.setStock(Math.max(0, cat.stock() + delta));
        }
        storage.putCatalog(cat);
    }

    private void handlePurchase(Player player, ShowcaseMenuHolder holder, ShowcaseStorage storage, ShowcaseConfig cfg, int slot) {
        String key = holder.catalogKey();
        UUID placementId = holder.placementId();
        CatalogItem cat = storage.catalog(key);
        if (cat == null) {
            player.closeInventory();
            return;
        }
        int qty = holder.purchaseQuantity();
        int maxCfg = cfg.maxPurchaseQuantity();
        int maxStock = cat.unlimitedStock() ? Integer.MAX_VALUE : cat.stock();
        int cap = maxStock;
        if (maxCfg > 0) {
            cap = Math.min(cap, maxCfg);
        }
        cap = Math.max(1, cap);

        switch (slot) {
            case 10 -> holder.setPurchaseQuantity(Math.max(1, qty - 8));
            case 11 -> holder.setPurchaseQuantity(Math.max(1, qty - 1));
            case 15 -> holder.setPurchaseQuantity(Math.min(cap, qty + 1));
            case 16 -> holder.setPurchaseQuantity(Math.min(cap, qty + 8));
            case 22 -> {
                plugin.purchaseService().tryPurchase(player, placementId, holder.catalogKey(), holder.purchaseQuantity());
                return;
            }
            case 26 -> {
                player.closeInventory();
                return;
            }
            default -> {
                return;
            }
        }
        CatalogItem fresh = storage.catalog(key);
        if (fresh != null) {
            int clamped = Math.min(cap, Math.max(1, holder.purchaseQuantity()));
            holder.setPurchaseQuantity(clamped);
            ShowcaseMenus.fillPurchase(plugin, holder, player.getOpenInventory().getTopInventory(), fresh);
        }
    }

}
