package com.trident.lands.map;

import com.trident.lands.claim.Claim;
import com.trident.lands.config.LandsConfig;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.Executor;

public final class MapIntegrationService {

    private final JavaPlugin plugin;
    private final Executor asyncExecutor;
    private volatile LandsConfig config;
    private volatile boolean dynmapAvailable;
    private volatile boolean bluemapAvailable;

    public MapIntegrationService(JavaPlugin plugin, Executor asyncExecutor, LandsConfig config) {
        this.plugin = plugin;
        this.asyncExecutor = asyncExecutor;
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public void initialize() {
        Plugin dynmap = Bukkit.getPluginManager().getPlugin("dynmap");
        Plugin bluemap = Bukkit.getPluginManager().getPlugin("BlueMap");
        dynmapAvailable = dynmap != null && dynmap.isEnabled() && config.map().dynmap().enabled();
        bluemapAvailable = bluemap != null && bluemap.isEnabled() && config.map().bluemap().enabled();
    }

    public void updateClaimMarker(Claim claim) {
        asyncExecutor.execute(() -> {
            if (dynmapAvailable) {
                plugin.getLogger().fine("Dynmap marker update for claim " + claim.claimId());
            }
            if (bluemapAvailable) {
                plugin.getLogger().fine("BlueMap marker update for claim " + claim.claimId());
            }
        });
    }

    public void deleteClaimMarker(Claim claim) {
        asyncExecutor.execute(() -> {
            if (dynmapAvailable || bluemapAvailable) {
                plugin.getLogger().fine("Map marker delete for claim " + claim.claimId());
            }
        });
    }
}
