package me.mork.trident.ranks.gui;

import com.nexomc.nexo.api.NexoItems;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class RankGuiItemFactory {

    record NexoBuildResult(ItemStack item, boolean nexoResolved) {
    }

    private RankGuiItemFactory() {
    }

    static ItemStack icon(Player player, Material fallback, String name, String... loreLines) {
        String nexoId = extractNexoId(loreLines);
        ItemStack stack = createNexoItem(nexoId);
        if (stack == null) {
            stack = new ItemStack(fallback == null ? Material.STONE : fallback);
        }

        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            if (name != null) {
                meta.setDisplayName(format(player, name));
            }

            List<String> lore = new ArrayList<>();
            for (String line : loreLines) {
                if (line == null) {
                    continue;
                }
                if (isInternalLoreLine(line)) {
                    continue;
                }
                lore.add(format(player, line));
            }
            if (!lore.isEmpty()) {
                meta.setLore(lore);
            } else {
                meta.setLore(null);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    static void applyLoreFrom(ItemStack source, ItemStack target, boolean copyName) {
        applyLoreOnly(source, target, copyName);
    }

    static void copyLoreOnly(ItemStack source, ItemStack target, boolean copyName) {
        applyLoreOnly(source, target, copyName);
    }

    static void applyLoreOnly(ItemStack source, ItemStack target, boolean copyName) {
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

    static void applyDisplayText(ItemStack source, ItemStack target, boolean copyName) {
        applyLoreOnly(source, target, copyName);
    }

    static ItemStack emptyButton() {
        return rawFromNexoId("empty_button", Material.GLASS_PANE);
    }

    static ItemStack rawFromNexoId(String configuredId, Material fallback) {
        NexoBuildResult result = buildFromNexoId(configuredId, fallback);
        return result.item();
    }

    static NexoBuildResult buildFromNexoId(String configuredId, Material fallback) {
        ItemStack nexo = createNexoItem(normalizeNexoId(configuredId));
        if (nexo != null) {
            return new NexoBuildResult(nexo, true);
        }
        return new NexoBuildResult(new ItemStack(fallback == null ? Material.STONE : fallback), false);
    }

    private static ItemStack createNexoItem(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("Nexo")) {
            return null;
        }
        try {
            var item = NexoItems.itemFromId(id);
            return item == null ? null : item.build();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String extractNexoId(String[] lines) {
        if (lines == null) {
            return null;
        }
        for (String raw : Arrays.asList(lines)) {
            if (raw == null) {
                continue;
            }
            String stripped = raw.replace("§", "").trim();
            String lower = stripped.toLowerCase(Locale.ROOT);
            if (lower.startsWith("8nexo=")) {
                return stripped.substring("8nexo=".length()).trim();
            }
            if (lower.startsWith("nexo=")) {
                return stripped.substring("nexo=".length()).trim();
            }
            if (lower.startsWith("nexo:")) {
                return stripped.substring("nexo:".length()).trim();
            }
        }
        return null;
    }

    private static String normalizeNexoId(String configuredId) {
        if (configuredId == null) {
            return null;
        }
        String trimmed = configuredId.trim();
        if (trimmed.toLowerCase(Locale.ROOT).startsWith("nexo:")) {
            return trimmed.substring("nexo:".length()).trim();
        }
        return trimmed;
    }

    private static boolean isInternalLoreLine(String line) {
        if (line == null) {
            return false;
        }
        String stripped = line.replace("§", "").trim().toLowerCase(Locale.ROOT);
        return stripped.startsWith("8nexo=")
                || stripped.startsWith("nexo=")
                || stripped.startsWith("nexo:")
                || stripped.startsWith("8logo=")
                || stripped.startsWith("logo=")
                || stripped.startsWith("8provider=")
                || stripped.startsWith("provider=")
                || stripped.startsWith("8item=")
                || stripped.startsWith("item=");
    }

    private static String format(Player player, String input) {
        String colored = input == null ? "" : input.replace('&', '§');
        if (player != null && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            try {
                return PlaceholderAPI.setPlaceholders(player, colored);
            } catch (Throwable ignored) {
                return colored;
            }
        }
        return colored;
    }
}
