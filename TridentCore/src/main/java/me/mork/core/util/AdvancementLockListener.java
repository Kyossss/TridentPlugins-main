package me.mork.core.util;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerJoinEvent;

public final class AdvancementLockListener implements Listener {

    private static final NamespacedKey ALLOWED =
            NamespacedKey.minecraft("story/root");

    // 1️⃣ Ensure the allowed advancement exists on join
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        Advancement root = Bukkit.getAdvancement(ALLOWED);
        if (root == null) return;

        AdvancementProgress progress = player.getAdvancementProgress(root);

        // Grant story/root only if not already completed
        if (!progress.isDone()) {
            for (String criteria : progress.getRemainingCriteria()) {
                progress.awardCriteria(criteria);
            }
        }
    }

    // 2️⃣ Instantly revoke ANY other advancement
    @EventHandler
    public void onAdvancement(PlayerAdvancementDoneEvent event) {
        NamespacedKey key = event.getAdvancement().getKey();

        // Allow ONLY story/root
        if (key.equals(ALLOWED)) return;

        Player player = event.getPlayer();
        Advancement advancement = event.getAdvancement();
        AdvancementProgress progress = player.getAdvancementProgress(advancement);

        // Revoke everything for this advancement
        for (String criteria : progress.getAwardedCriteria()) {
            progress.revokeCriteria(criteria);
        }
    }
}
