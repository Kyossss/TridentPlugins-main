package com.trident.lands.config;

import org.bukkit.plugin.java.JavaPlugin;

public final class ConfigValidationService {

    private final JavaPlugin plugin;

    public ConfigValidationService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void validate() {
        plugin.getConfig().options().copyDefaults(true);
        plugin.saveConfig();

        if (plugin.getConfig().getInt("claims.max-chunks-per-player", 1) <= 0) {
            plugin.getLogger().warning("[Config] claims.max-chunks-per-player should be > 0");
        }
        if (plugin.getConfig().getInt("border.duration-seconds", 1) <= 0) {
            plugin.getLogger().warning("[Config] border.duration-seconds should be > 0");
        }
        int mapSize = plugin.getConfig().getInt("map.size", 5);
        if (mapSize != 3 && mapSize != 5) {
            plugin.getLogger().warning("[Config] map.size should be 3 or 5 (got " + mapSize + ").");
        }
        if (plugin.getConfig().getInt("tax.interval-hours", 24) <= 0) {
            plugin.getLogger().warning("[Config] tax.interval-hours should be > 0.");
        }
    }
}
