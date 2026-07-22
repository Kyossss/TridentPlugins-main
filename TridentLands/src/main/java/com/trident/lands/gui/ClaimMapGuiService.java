package com.trident.lands.gui;

import com.trident.lands.claim.Claim;
import com.trident.lands.service.ClaimManager;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.Bukkit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class ClaimMapGuiService {

    private final GuiSessionRegistry sessionRegistry;
    private final ClaimManager claimManager;
    private final JavaPlugin plugin;
    private final LegacyComponentSerializer legacy = LegacyComponentSerializer.legacyAmpersand();

    public ClaimMapGuiService(JavaPlugin plugin, GuiSessionRegistry sessionRegistry, ClaimManager claimManager) {
        this.plugin = plugin;
        this.sessionRegistry = sessionRegistry;
        this.claimManager = claimManager;
    }

    public void open(Player player, int size) {
        int normalized = size <= 3 ? 3 : 5;
        int inventorySize = normalized == 3 ? 27 : 54;
        Inventory inv = Bukkit.createInventory(player, inventorySize, legacy.deserialize("&2Claim Map"));
        Map<Integer, Consumer<Player>> handlers = new HashMap<>();

        Chunk center = player.getChunk();
        int half = normalized / 2;
        int rowStart = normalized == 3 ? 10 : 19;
        for (int dz = -half; dz <= half; dz++) {
            for (int dx = -half; dx <= half; dx++) {
                int slot = rowStart + ((dz + half) * 9) + (dx + half);
                Chunk chunk = center.getWorld().getChunkAt(center.getX() + dx, center.getZ() + dz);
                Claim claim = claimManager.getClaimAt(chunk.getBlock(0, 64, 0).getLocation()).orElse(null);
                Material mat = claim == null ? Material.GRAY_STAINED_GLASS_PANE
                        : claim.ownerUUID().equals(player.getUniqueId()) ? Material.GREEN_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE;
                ItemStack item = new ItemStack(mat);
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    meta.displayName(legacy.deserialize("&fChunk " + chunk.getX() + ", " + chunk.getZ()));
                    meta.lore(List.of(
                            legacy.deserialize(claim == null ? "&7Unclaimed" : "&a" + claim.name()),
                            legacy.deserialize(claim == null ? "&8Owner: none" : "&8Owner: " + Bukkit.getOfflinePlayer(claim.ownerUUID()).getName()),
                            legacy.deserialize(claim == null ? "&8Icon: none" : "&8Icon: " + claim.icon()),
                            legacy.deserialize("&8Click to toggle claim")
                    ));
                    item.setItemMeta(meta);
                }
                inv.setItem(slot, item);
                handlers.put(slot, p -> {
                    if (claim == null) {
                        claimManager.createClaim(p, chunk).exceptionally(ex -> null);
                    } else if (claim.ownerUUID().equals(p.getUniqueId())) {
                        claimManager.removeClaim(chunk);
                    }
                    Bukkit.getScheduler().runTaskLater(plugin, () -> open(p, size), 2L);
                });
            }
        }

        sessionRegistry.register(player, handlers);
        player.openInventory(inv);
    }
}
