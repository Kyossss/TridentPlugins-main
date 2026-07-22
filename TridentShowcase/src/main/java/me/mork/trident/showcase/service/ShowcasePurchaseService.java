package me.mork.trident.showcase.service;

import java.util.HashMap;
import java.util.Objects;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.api.economy.EconomyService;
import me.mork.trident.showcase.TridentShowcase;
import me.mork.trident.showcase.config.ShowcaseConfig;
import me.mork.trident.showcase.model.CatalogItem;
import me.mork.trident.showcase.model.PlacedShowcase;
import me.mork.trident.showcase.nexo.NexoUtil;
import me.mork.trident.showcase.storage.ShowcaseStorage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class ShowcasePurchaseService {

    private final TridentShowcase plugin;

    public ShowcasePurchaseService(TridentShowcase plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    public void tryPurchase(Player player, java.util.UUID placementId, String catalogKey, int quantity) {
        ShowcaseStorage storage = plugin.storage();
        ShowcaseConfig cfg = plugin.showcaseConfig();
        PlacedShowcase ps = storage.showcase(placementId);
        if (ps == null || !ps.catalogKey().equals(catalogKey)) {
            player.closeInventory();
            return;
        }
        CatalogItem cat = storage.catalog(catalogKey);
        if (cat == null) {
            player.closeInventory();
            return;
        }
        int qty = Math.max(1, quantity);
        int maxCfg = cfg.maxPurchaseQuantity();
        if (maxCfg > 0) {
            qty = Math.min(qty, maxCfg);
        }
        if (!cat.unlimitedStock()) {
            qty = Math.min(qty, Math.max(0, cat.stock()));
        }
        if (qty < 1) {
            player.sendMessage(cfg.prefixed(cfg.message("insufficient-stock")));
            return;
        }
        long unit = cat.price();
        long total;
        try {
            total = Math.multiplyExact(unit, qty);
        } catch (ArithmeticException ex) {
            player.sendMessage(cfg.prefixed(Component.text("Invalid total price.", NamedTextColor.RED)));
            return;
        }

        EconomyService economy = resolveEconomy();
        String currency = cfg.economyCurrency();
        if (economy == null) {
            player.sendMessage(cfg.prefixed(cfg.message("economy-missing")));
            return;
        }
        if (!economy.has(player.getUniqueId(), currency, total)) {
            player.sendMessage(cfg.prefixed(cfg.message("insufficient-funds")));
            return;
        }

        ItemStack template = NexoUtil.createItem(cat.nexoId());
        if (template == null) {
            player.sendMessage(cfg.prefixed(Component.text("Item unavailable.", NamedTextColor.RED)));
            return;
        }

        if (!economy.withdraw(player.getUniqueId(), currency, total)) {
            player.sendMessage(cfg.prefixed(cfg.message("insufficient-funds")));
            return;
        }

        if (!cat.unlimitedStock()) {
            cat.setStock(cat.stock() - qty);
            storage.putCatalog(cat);
        }

        giveStacks(player, template, qty);
        player.closeInventory();
        player.sendMessage(cfg.prefixed(cfg.message(
                "purchase-success",
                "{amount}", String.valueOf(qty),
                "{total}", String.valueOf(total))));
    }

    private EconomyService resolveEconomy() {
        var reg = Bukkit.getServicesManager().getRegistration(TridentCoreApi.class);
        if (reg == null) {
            return null;
        }
        return reg.getProvider().economy();
    }

    private void giveStacks(Player player, ItemStack template, int qty) {
        PlayerInventory inv = player.getInventory();
        int remaining = qty;
        while (remaining > 0) {
            int stackSize = Math.min(64, remaining);
            ItemStack give = template.clone();
            give.setAmount(stackSize);
            HashMap<Integer, ItemStack> overflow = inv.addItem(give);
            if (!overflow.isEmpty()) {
                ShowcaseConfig cfg = plugin.showcaseConfig();
                player.sendMessage(cfg.prefixed(cfg.message("inventory-full")));
                for (ItemStack drop : overflow.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);
                }
            }
            remaining -= stackSize;
        }
    }
}
