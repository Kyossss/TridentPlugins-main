package com.trident.lands.storage.snapshot;

import com.trident.lands.claim.Claim;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class ClaimSnapshotService {

    private final JavaPlugin plugin;
    private final Executor asyncExecutor;
    private final File snapshotDir;

    public ClaimSnapshotService(JavaPlugin plugin, Executor asyncExecutor) {
        this.plugin = plugin;
        this.asyncExecutor = asyncExecutor;
        this.snapshotDir = new File(plugin.getDataFolder(), "snapshots");
        if (!snapshotDir.exists()) {
            snapshotDir.mkdirs();
        }
    }

    public CompletableFuture<File> createSnapshot(Claim claim) {
        Map<String, String> blocks = capture(claim);
        return CompletableFuture.supplyAsync(() -> {
            File file = new File(snapshotDir, claim.claimId() + ".yml");
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.set("claim.id", claim.claimId().toString());
            yaml.set("claim.world", claim.world());
            yaml.set("claim.x", claim.chunkX());
            yaml.set("claim.z", claim.chunkZ());
            yaml.set("claim.name", claim.name());
            yaml.set("claim.icon", claim.icon());
            yaml.set("blocks", blocks);
            try {
                yaml.save(file);
            } catch (Exception e) {
                throw new RuntimeException("Failed to save snapshot", e);
            }
            return file;
        }, asyncExecutor);
    }

    public CompletableFuture<Boolean> restoreSnapshot(Claim claim) {
        File file = new File(snapshotDir, claim.claimId() + ".yml");
        if (!file.exists()) {
            return CompletableFuture.completedFuture(false);
        }
        return CompletableFuture.supplyAsync(() -> {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            Map<String, Object> raw = yaml.getConfigurationSection("blocks").getValues(false);
            Map<String, Material> blocks = new HashMap<>();
            for (Map.Entry<String, Object> entry : raw.entrySet()) {
                Material material = Material.matchMaterial(String.valueOf(entry.getValue()));
                blocks.put(entry.getKey(), material == null ? Material.AIR : material);
            }
            Bukkit.getScheduler().runTask(plugin, () -> restoreBlocks(claim, blocks));
            return true;
        }, asyncExecutor);
    }

    private Map<String, String> capture(Claim claim) {
        Map<String, String> blocks = new HashMap<>();
        World world = Bukkit.getWorld(claim.world());
        if (world == null) {
            return blocks;
        }
        int baseX = claim.chunkX() << 4;
        int baseZ = claim.chunkZ() << 4;
        int minY = world.getMinHeight();
        int maxY = Math.min(world.getMaxHeight(), minY + 32);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = minY; y < maxY; y++) {
                    Material material = world.getBlockAt(baseX + x, y, baseZ + z).getType();
                    if (material == Material.AIR) {
                        continue;
                    }
                    blocks.put(x + ":" + y + ":" + z, material.name());
                }
            }
        }
        return blocks;
    }

    private void restoreBlocks(Claim claim, Map<String, Material> blocks) {
        World world = Bukkit.getWorld(claim.world());
        if (world == null) {
            return;
        }
        int baseX = claim.chunkX() << 4;
        int baseZ = claim.chunkZ() << 4;
        blocks.forEach((key, material) -> {
            String[] split = key.split(":");
            int x = Integer.parseInt(split[0]);
            int y = Integer.parseInt(split[1]);
            int z = Integer.parseInt(split[2]);
            world.getBlockAt(baseX + x, y, baseZ + z).setType(material, false);
        });
    }
}
