package com.trident.lands.border;

import com.trident.lands.claim.Claim;
import com.trident.lands.config.LandsConfig;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BorderRenderService {

    private final JavaPlugin plugin;
    private final Map<UUID, BukkitTask> activeRenders = new ConcurrentHashMap<>();
    private volatile LandsConfig config;

    public BorderRenderService(JavaPlugin plugin, LandsConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public int activeRenders() {
        return activeRenders.size();
    }

    public void cancel(Player player) {
        BukkitTask task = activeRenders.remove(player.getUniqueId());
        if (task != null) {
            task.cancel();
        }
    }

    public void show(Player player, Claim claim) {
        cancel(player);
        int durationTicks = Math.max(20, config.border().durationSeconds() * 20);
        int height = Math.max(1, config.border().height());
        BorderMode mode = BorderMode.from(config.border().mode());
        World world = player.getWorld();
        int baseX = claim.chunkX() << 4;
        int baseZ = claim.chunkZ() << 4;

        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!player.isOnline() || !player.getWorld().equals(world)) {
                    cancel(player);
                    return;
                }
                switch (mode) {
                    case PARTICLE -> renderParticle(world, baseX, baseZ, player, height, config.border().showCorners());
                    case VERTICAL_WALL -> renderVertical(world, baseX, baseZ, player, height);
                    case ANIMATED_PREVIEW -> renderAnimated(world, baseX, baseZ, player, height, tick++);
                }
            }
        }, 0L, 10L);
        activeRenders.put(player.getUniqueId(), task);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> cancel(player), durationTicks);
    }

    private void renderParticle(World world, int baseX, int baseZ, Player player, int height, boolean corners) {
        int y = player.getLocation().getBlockY();
        for (int i = 0; i <= 16; i++) {
            spawn(world, baseX + i, y, baseZ);
            spawn(world, baseX + i, y, baseZ + 16);
            spawn(world, baseX, y, baseZ + i);
            spawn(world, baseX + 16, y, baseZ + i);
        }
        if (corners) {
            for (int h = 0; h < height; h++) {
                spawn(world, baseX, y + h, baseZ);
                spawn(world, baseX + 16, y + h, baseZ);
                spawn(world, baseX, y + h, baseZ + 16);
                spawn(world, baseX + 16, y + h, baseZ + 16);
            }
        }
    }

    private void renderVertical(World world, int baseX, int baseZ, Player player, int height) {
        int y = player.getLocation().getBlockY();
        for (int h = 0; h < height; h++) {
            for (int i = 0; i <= 16; i++) {
                spawn(world, baseX + i, y + h, baseZ);
                spawn(world, baseX + i, y + h, baseZ + 16);
                spawn(world, baseX, y + h, baseZ + i);
                spawn(world, baseX + 16, y + h, baseZ + i);
            }
        }
    }

    private void renderAnimated(World world, int baseX, int baseZ, Player player, int height, int tick) {
        int y = player.getLocation().getBlockY();
        int offset = tick % 16;
        for (int h = 0; h < Math.max(1, height / 2); h++) {
            spawn(world, baseX + offset, y + h, baseZ);
            spawn(world, baseX + offset, y + h, baseZ + 16);
            spawn(world, baseX, y + h, baseZ + offset);
            spawn(world, baseX + 16, y + h, baseZ + offset);
        }
    }

    private void spawn(World world, int x, int y, int z) {
        world.spawnParticle(
                Particle.DUST,
                new Location(world, x + 0.5, y + 0.2, z + 0.5),
                1,
                new Particle.DustOptions(Color.AQUA, 1.1f)
        );
    }
}
