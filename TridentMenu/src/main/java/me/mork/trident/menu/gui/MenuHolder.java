package me.mork.trident.menu.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class MenuHolder implements InventoryHolder {

    private final MenuSession session;
    private Inventory inventory;

    public MenuHolder(MenuSession session) {
        this.session = session;
    }

    /**
     * Must be the {@link Inventory} instance returned by {@link org.bukkit.Bukkit#createInventory}
     * for this holder. Do not return {@link MenuSession#inventory()} here — that reference is
     * replaced on every rebuild and would desync the open inventory from this holder.
     */
    void bindInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public MenuSession session() {
        return session;
    }
}
