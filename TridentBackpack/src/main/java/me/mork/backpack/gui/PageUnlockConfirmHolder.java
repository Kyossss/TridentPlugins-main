package me.mork.backpack.gui;

import me.mork.backpack.ui.BackpackContext;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class PageUnlockConfirmHolder implements InventoryHolder {

    private final BackpackContext context;

    public PageUnlockConfirmHolder(BackpackContext context) {
        this.context = context;
    }

    public BackpackContext getContext() {
        return context;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
