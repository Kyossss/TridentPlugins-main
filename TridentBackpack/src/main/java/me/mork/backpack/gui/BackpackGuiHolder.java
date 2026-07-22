package me.mork.backpack.gui;

import me.mork.backpack.ui.BackpackContext;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class BackpackGuiHolder implements InventoryHolder {

    private final BackpackContext context;
    private Inventory inventory; // ✅ STORE INVENTORY

    public BackpackGuiHolder(BackpackContext context) {
        this.context = context;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory; // ✅ NEVER NULL
    }

    public BackpackContext getContext() {
        return context;
    }
}
