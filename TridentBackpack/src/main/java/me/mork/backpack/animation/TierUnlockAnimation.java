package me.mork.backpack.animation;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TierUnlockAnimation {

    private TierUnlockAnimation() {}

    /* =========================
       CONSTANTS
       ========================= */
    private static final int SLOTS_PER_ROW = 9;
    private static final int LAST_STORAGE_SLOT = 44;

    private static final ItemStack DEFAULT_ANIMATION_ITEM =
            new ItemStack(Material.GLASS_PANE);

    private static final Set<UUID> ACTIVE_ANIMATIONS =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    /* =========================
       PUBLIC API
       ========================= */

    public static boolean play(
            Player player,
            Inventory inventory,
            int rowIndex,
            JavaPlugin plugin,
            ItemStack animationItem,
            boolean enabled,
            long slotDelayTicks,
            Runnable onFinish
    ) {
        Objects.requireNonNull(plugin, "plugin");

        // Row 1 is always unlocked
        if (rowIndex <= 1) {
            if (onFinish != null) onFinish.run();
            return true;
        }

        if (!enabled) {
            if (onFinish != null) {
                onFinish.run();
            }
            return true;
        }

        if (!ACTIVE_ANIMATIONS.add(player.getUniqueId())) {
            return false;
        }

        playInitialEffects(player);
        ItemStack resolved = animationItem != null
                ? animationItem
                : DEFAULT_ANIMATION_ITEM;
        long interval = Math.max(1L, slotDelayTicks);
        animateRow(
                player,
                inventory,
                rowIndex,
                plugin,
                resolved,
                interval,
                onFinish
        );
        return true;
    }

    /* =========================
       INITIAL EFFECTS
       ========================= */
    private static void playInitialEffects(Player player) {
        player.playSound(
                player.getLocation(),
                Sound.BLOCK_AMETHYST_BLOCK_CHIME,
                1f,
                1.2f
        );

        player.spawnParticle(
                Particle.ITEM,
                player.getLocation().add(0, 1, 0),
                20,
                0.4, 0.4, 0.4,
                new ItemStack(Material.GLASS)
        );
    }

    /* =========================
       ROW ANIMATION
       ========================= */
    private static void animateRow(
            Player player,
            Inventory inventory,
            int rowIndex,
            JavaPlugin plugin,
            ItemStack animationItem,
            long slotDelayTicks,
            Runnable onFinish
    ) {

        int startSlot = (rowIndex - 1) * SLOTS_PER_ROW;
        int endSlot = Math.min(startSlot + SLOTS_PER_ROW - 1, LAST_STORAGE_SLOT);

        new BukkitRunnable() {

            int slot = startSlot;

            @Override
            public void run() {

                // Inventory safety
                if (player.getOpenInventory().getTopInventory() != inventory) {
                    cancel();
                    ACTIVE_ANIMATIONS.remove(player.getUniqueId());
                    return;
                }

                // Finished animation
                if (slot > endSlot) {
                    cancel();
                    ACTIVE_ANIMATIONS.remove(player.getUniqueId());

                    // 🔥 CLEAR the row (THIS WAS MISSING)
                    for (int i = startSlot; i <= endSlot; i++) {
                        inventory.setItem(i, null);
                    }

                    if (onFinish != null) {
                        onFinish.run();
                    }
                    return;
                }

                // Break effect per slot
                inventory.setItem(slot, animationItem.clone());

                player.playSound(
                        player.getLocation(),
                        Sound.BLOCK_GLASS_BREAK,
                        0.6f,
                        1.2f
                );

                slot++;
            }

        }.runTaskTimer(plugin, 0L, slotDelayTicks);
    }

    public static boolean isAnimating(Player player) {
        return ACTIVE_ANIMATIONS.contains(player.getUniqueId());
    }

    public static void blocked(Player player) {
        player.playSound(
                player.getLocation(),
                Sound.BLOCK_NOTE_BLOCK_BASS,
                1.0f,
                0.6f
        );

        player.spawnParticle(
                Particle.SMOKE,
                player.getLocation().add(0, 1, 0),
                10,
                0.3, 0.3, 0.3,
                0
        );
    }
}
