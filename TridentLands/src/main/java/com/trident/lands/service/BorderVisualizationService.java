package com.trident.lands.service;

import com.trident.lands.claim.Claim;
import com.trident.lands.border.BorderRenderService;
import com.trident.lands.config.LandsConfig;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class BorderVisualizationService {

    private final BorderRenderService renderer;
    private volatile LandsConfig config;

    public BorderVisualizationService(JavaPlugin plugin, LandsConfig config) {
        this.renderer = new BorderRenderService(plugin, config);
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
        this.renderer.updateConfig(config);
    }

    public int activeRenderTasks() {
        return renderer.activeRenders();
    }

    public void showBorder(Player player, Claim claim) {
        if (!config.visual().borderParticles() && "PARTICLE".equalsIgnoreCase(config.border().mode())) {
            player.sendRichMessage("<red>Border visualization is disabled.");
            return;
        }
        renderer.show(player, claim);
    }
}
