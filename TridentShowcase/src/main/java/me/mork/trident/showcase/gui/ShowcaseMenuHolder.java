package me.mork.trident.showcase.gui;

import java.util.UUID;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class ShowcaseMenuHolder implements InventoryHolder {

    public enum Kind {
        CATALOG_PICK,
        PURCHASE,
        ADMIN_CATALOG,
        ADMIN_EDIT
    }

    private final Kind kind;
    private final UUID viewerId;
    private String catalogKey;
    private UUID placementId;
    private int purchaseQuantity = 1;
    private int adminPage;
    private boolean confirmDelete;
    private Inventory inventory;

    public ShowcaseMenuHolder(Kind kind, UUID viewerId) {
        this.kind = kind;
        this.viewerId = viewerId;
    }

    public Kind kind() {
        return kind;
    }

    public UUID viewerId() {
        return viewerId;
    }

    public String catalogKey() {
        return catalogKey;
    }

    public void setCatalogKey(String catalogKey) {
        this.catalogKey = catalogKey;
    }

    public UUID placementId() {
        return placementId;
    }

    public void setPlacementId(UUID placementId) {
        this.placementId = placementId;
    }

    public int purchaseQuantity() {
        return purchaseQuantity;
    }

    public void setPurchaseQuantity(int purchaseQuantity) {
        this.purchaseQuantity = Math.max(1, purchaseQuantity);
    }

    public int adminPage() {
        return adminPage;
    }

    public void setAdminPage(int adminPage) {
        this.adminPage = Math.max(0, adminPage);
    }

    public boolean confirmDelete() {
        return confirmDelete;
    }

    public void setConfirmDelete(boolean confirmDelete) {
        this.confirmDelete = confirmDelete;
    }

    public void bind(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
