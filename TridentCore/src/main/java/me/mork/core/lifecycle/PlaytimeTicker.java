package me.mork.core.lifecycle;

import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

public class PlaytimeTicker extends BukkitRunnable {

    private final Plugin plugin;
    private final ProfileManager profileManager;

    public PlaytimeTicker(Plugin plugin, ProfileManager profileManager) {
        this.plugin = plugin;
        this.profileManager = profileManager;
    }

    @Override
    public void run() {
        profileManager.getAllProfiles().forEach(profile ->
                profile.addPlaytimeMinutes(1)
        );
    }

    public void start() {
        // 1 minute = 1200 ticks
        runTaskTimer(
                plugin,
                1200L,
                1200L
        );
    }
}
