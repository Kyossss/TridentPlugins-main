package me.mork.backpack.state;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class BackpackStorageState {

    // page -> ItemStack[45]
    private final Map<Integer, ItemStack[]> pages = new HashMap<>();

    /* ========================= */
    /* === PAGE ACCESS === */
    /* ========================= */

    public ItemStack[] getPage(int page) {
        return pages.computeIfAbsent(page, p -> new ItemStack[45]);
    }

    public void setPage(int page, ItemStack[] contents) {
        if (contents.length != 45) {
            throw new IllegalArgumentException("Backpack page must be 45 slots");
        }

        // 🔑 CRITICAL FIX: sanitize before storing
        ItemStack[] clean = new ItemStack[45];

        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];

            if (isStorageItem(item)) {
                clean[i] = item;
            } else {
                clean[i] = null;
            }
        }

        pages.put(page, clean);
    }

    public boolean hasPage(int page) {
        return pages.containsKey(page);
    }

    public void clearPage(int page) {
        pages.remove(page);
    }

    public void clearAll() {
        pages.clear();
    }

    /* ========================= */
    /* === INTERNAL === */
    /* ========================= */

    public Map<Integer, ItemStack[]> getAllPages() {
        return pages;
    }

    /* ========================= */
    /* === FILTER === */
    /* ========================= */

    private boolean isStorageItem(ItemStack item) {
        if (item == null) return false;

        Material type = item.getType();

        // ❌ Never store UI / animation panes
        if (type == Material.WHITE_STAINED_GLASS_PANE) return false;
        if (type == Material.GRAY_STAINED_GLASS_PANE) return false;
        if (type == Material.BLACK_STAINED_GLASS_PANE) return false;

        // ❌ Future-proof: name-based UI check
        if (item.hasItemMeta()
                && item.getItemMeta().hasDisplayName()
                && item.getItemMeta().getDisplayName().contains("§")) {
            return false;
        }

        return true;
    }
}
