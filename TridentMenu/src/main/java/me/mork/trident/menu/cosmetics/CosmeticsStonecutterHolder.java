package me.mork.trident.menu.cosmetics;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class CosmeticsStonecutterHolder implements InventoryHolder {

    private final CosmeticsWrapService wraps;

    public CosmeticsStonecutterHolder(CosmeticsWrapService wraps) {
        this.wraps = wraps;
    }

    public CosmeticsWrapService wraps() {
        return wraps;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
