package com.trident.lands.service;

import com.trident.lands.config.LandsConfig;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TeleportService {

    private final JavaPlugin plugin;
    private final Map<UUID, Location> homes = new ConcurrentHashMap<>();
    private volatile LandsConfig config;

    public TeleportService(JavaPlugin plugin, LandsConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public void setHome(Player player) {
        homes.put(player.getUniqueId(), player.getLocation());
    }

    public Location getHome(UUID player) {
        return homes.get(player);
    }

    public void teleportHome(Player player) {
        Location target = homes.get(player.getUniqueId());
        if (target == null) {
            player.sendRichMessage("<red>You do not have a land home set.");
            return;
        }

        int delay = Math.max(config.teleport().delay(), 0);
        if (delay == 0) {
            player.teleportAsync(target);
            return;
        }

        player.sendRichMessage("<yellow>Teleporting in <gold>" + delay + "</gold> seconds...</yellow>");
        plugin.getServer().getScheduler().runTaskLater(
                plugin,
                () -> player.teleportAsync(target),
                delay * 20L
        );
    }
}
