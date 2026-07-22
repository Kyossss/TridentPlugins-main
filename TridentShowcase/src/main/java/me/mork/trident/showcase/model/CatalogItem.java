package me.mork.trident.showcase.model;

import java.util.Objects;

public final class CatalogItem {

    private final String key;
    private String displayName;
    private final String nexoId;
    private long price;
    private int stock;

    public CatalogItem(String key, String displayName, String nexoId, long price, int stock) {
        this.key = Objects.requireNonNull(key, "key");
        this.displayName = displayName != null ? displayName : key;
        this.nexoId = Objects.requireNonNull(nexoId, "nexoId");
        this.price = Math.max(0L, price);
        this.stock = stock;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName != null ? displayName : key;
    }

    public String nexoId() {
        return nexoId;
    }

    public long price() {
        return price;
    }

    public void setPrice(long price) {
        this.price = Math.max(0L, price);
    }

    public int stock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public boolean unlimitedStock() {
        return stock < 0;
    }

    public int effectiveStock() {
        return unlimitedStock() ? Integer.MAX_VALUE : stock;
    }
}
