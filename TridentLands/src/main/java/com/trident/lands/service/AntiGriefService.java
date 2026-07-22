package com.trident.lands.service;

import com.trident.lands.config.LandsConfig;
import com.trident.lands.storage.antigrief.AntiGriefLogRepository;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AntiGriefService {

    private final AntiGriefLogRepository repository;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private volatile LandsConfig config;

    public AntiGriefService(AntiGriefLogRepository repository, LandsConfig config) {
        this.repository = repository;
        this.config = config;
    }

    public java.util.concurrent.CompletableFuture<Void> initialize() {
        return repository.initialize();
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public void record(Player player, Location location, String type) {
        if (!config.antiGrief().enabled() || location.getWorld() == null) {
            return;
        }
        String key = player.getUniqueId() + ":" + type;
        WindowCounter counter = counters.computeIfAbsent(key, ignored -> new WindowCounter());
        int count = counter.increment(config.antiGrief().windowSeconds());
        int threshold = threshold(type);
        if (count < threshold) {
            return;
        }
        repository.log(location.getWorld().getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ(), player.getUniqueId(), type, count);
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission("tridentlands.admin")) {
                online.sendRichMessage("<red>[AntiGrief] Suspicious " + type + " by " + player.getName() + " (" + count + ")");
            }
        }
        counter.reset();
    }

    private int threshold(String type) {
        return switch (type) {
            case "BLOCK_BREAK" -> config.antiGrief().blockBreakThreshold();
            case "TNT" -> config.antiGrief().tntThreshold();
            case "LAVA" -> config.antiGrief().lavaThreshold();
            case "CONTAINER" -> config.antiGrief().containerThreshold();
            default -> Integer.MAX_VALUE;
        };
    }

    private static final class WindowCounter {
        private long windowStart;
        private int count;

        int increment(int windowSeconds) {
            long now = System.currentTimeMillis();
            if (windowStart == 0L || now - windowStart > windowSeconds * 1000L) {
                windowStart = now;
                count = 0;
            }
            count++;
            return count;
        }

        void reset() {
            windowStart = System.currentTimeMillis();
            count = 0;
        }
    }
}
