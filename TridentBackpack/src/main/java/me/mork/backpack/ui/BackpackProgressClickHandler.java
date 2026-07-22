package me.mork.backpack.ui;

import me.mork.backpack.animation.TierUnlockAnimation;
import me.mork.backpack.gui.BackpackItemFactory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public final class BackpackProgressClickHandler {

    private BackpackProgressClickHandler() {}

    public static void handleClick(
            Player player,
            Inventory inventory,
            BackpackContext context
    ) {
        if (TierUnlockAnimation.isAnimating(player)) {
            TierUnlockAnimation.blocked(player);
            return;
        }

        int unlockedRows = context.unlockedRows();
        int maxRows = context.maxRows();

        /* =========================
           ROW UNLOCK
           ========================= */
        if (unlockedRows < maxRows) {

            if (!context.canUnlockNextRow(player, true)) {
                TierUnlockAnimation.blocked(player);
                return;
            }

            // FIRST CLICK → ARM
            if (!context.isUnlockArmed()) {
                context.armUnlock();
                context.refresh(player); // update lore: "Click again to unlock"
                return;
            }

            // SECOND CLICK → UNLOCK
            context.clearUnlockArm();

            int nextRow = unlockedRows + 1;

            if (context.page() >= 3 && context.nextRowCurrency().isCurrency()) {
                if (!context.beginPurchase()) {
                    player.sendMessage("§cPurchase already processing.");
                    return;
                }
            }

            if (!context.config().isUnlockAnimationEnabled()) {
                context.unlockRow(player, nextRow);
                context.refresh(player);
                return;
            }

            TierUnlockAnimation.play(
                    player,
                    inventory,
                    nextRow,
                    context.plugin(),
                    BackpackItemFactory.unlockedStorage(context.config()),
                    true,
                    context.config().getUnlockAnimationSlotDelayTicks(),
                    () -> {
                        context.unlockRow(player, nextRow);
                        context.refresh(player);
                    }
            );
            return;
        }

        /* =========================
           PAGE UNLOCK
           ========================= */
        if (!context.canUnlockNextPage(player, true)) {
            TierUnlockAnimation.blocked(player);
            return;
        }

        // FIRST CLICK → ARM
        if (!context.isUnlockArmed()) {
            context.armUnlock();
            context.refresh(player); // lore: "Click again to unlock next page"
            return;
        }

        // SECOND CLICK → UNLOCK PAGE
        context.clearUnlockArm();

        if (context.page() + 1 >= 3 && context.nextPageCurrency().isCurrency()) {
            if (!context.beginPurchase()) {
                player.sendMessage("§cPurchase already processing.");
                return;
            }
        }

        if (!context.config().isUnlockAnimationEnabled()) {
            context.unlockNextPage(player);
            context.refresh(player);
            return;
        }

        TierUnlockAnimation.play(
                player,
                inventory,
                1, // visual only, page unlock animation
                context.plugin(),
                BackpackItemFactory.unlockedStorage(context.config()),
                true,
                context.config().getUnlockAnimationSlotDelayTicks(),
                () -> {
                    context.unlockNextPage(player);

                    // 🔑 MOVE PLAYER TO NEXT PAGE
                    context.plugin()
                            .getServer()
                            .getScheduler()
                            .runTask(
                                    context.plugin(),
                                    () -> context.refresh(player)
                            );
                }
        );
    }
}
