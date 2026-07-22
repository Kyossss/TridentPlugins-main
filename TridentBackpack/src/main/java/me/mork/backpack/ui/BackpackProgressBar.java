package me.mork.backpack.ui;

import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.nexo.NexoHook;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;

public final class BackpackProgressBar {

    private BackpackProgressBar() {}

    public static final int BAR_SLOT = 51;
    public static final int[] CLICK_STRIP = {47, 48, 49, 50, 51};

    public static void render(
            Inventory inventory,
            int unlockedRows,
            int maxRows,
            BackpackConfig config,
            List<String> lore
    ) {
        Objects.requireNonNull(config, "config");
        int clamped = Math.min(unlockedRows, maxRows);
        String barId = config.getTierProgressNexo(clamped);

        ItemStack bar;
        boolean resolved = false;
        String fallbackReason = null;
        try {
            if (barId == null || barId.isBlank()) {
                fallbackReason = "missing_config";
                bar = null;
            } else if (!NexoHook.isEnabled()) {
                fallbackReason = "nexo_disabled";
                bar = null;
            } else {
                bar = NexoHook.createItem(barId);
            }
            resolved = bar != null;
        } catch (Throwable t) {
            return; // 🔑 NEVER crash GUI
        }

        if (bar == null) {
            if (config.isDebugUi()) {
                Bukkit.getLogger().info(
                        "[BackpackUI] tier-progress fallback requestedId="
                                + barId + " resolved=false reason="
                                + (fallbackReason != null
                                ? fallbackReason
                                : "missing_or_invalid")
                );
            }
            bar = new ItemStack(Material.PAPER);
        }

        try {
            ItemMeta meta = bar.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§fProgress Bar");
                if (lore != null) {
                    meta.setLore(lore);
                }
                bar.setItemMeta(meta);
            }
        } catch (Throwable t) {
            return; // 🔑 NEVER crash GUI
        }

        if (config.isDebugUi()) {
            Bukkit.getLogger().info(
                    "[BackpackUI] tier-progress requestedId=" + barId
                            + " resolved=" + resolved + " fallback="
                            + (!resolved)
            );
        }
        inventory.setItem(BAR_SLOT, bar.clone());

        for (int slot : CLICK_STRIP) {
            if (slot == BAR_SLOT) {
                continue;
            }
            ItemStack filler = NexoHook.createItem("empty_button");
            if (filler == null) {
                filler = new ItemStack(Material.GLASS_PANE);
            }
            applyLoreOnly(bar, filler, true);
            inventory.setItem(slot, filler.clone());
        }
    }

    private static void applyLoreOnly(ItemStack source, ItemStack target, boolean copyName) {
        if (source == null || target == null) {
            return;
        }
        ItemMeta sourceMeta = source.getItemMeta();
        ItemMeta targetMeta = target.getItemMeta();
        if (sourceMeta == null || targetMeta == null) {
            return;
        }

        targetMeta.setLore(sourceMeta.hasLore() ? sourceMeta.getLore() : null);
        if (copyName) {
            targetMeta.setDisplayName(sourceMeta.hasDisplayName() ? sourceMeta.getDisplayName() : null);
        }
        target.setItemMeta(targetMeta);
    }

}
