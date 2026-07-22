package me.mork.backpack.ui;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class BackpackProgressLoreBuilder {

    private BackpackProgressLoreBuilder() {}

    public static List<String> build(
            Player player,
            BackpackContext context
    ) {
        List<String> lore = new ArrayList<>();

        int unlocked = context.unlockedRows();
        int max = context.maxRows();

        /* =========================
           ROW UNLOCK
           ========================= */
        if (unlocked < max) {

            int next = unlocked + 1;

            String requiredRank = context.requiredRankForNextRow();
            if (requiredRank == null) requiredRank = "None";

            lore.add("§7Progress: §fTier §e" + unlocked + "§7 / §e" + max);
            lore.add("§7Next Unlock: §eTier " + next);
            lore.add("");

            lore.add("§7Requirement:");
            if (context.page() >= 3) {
                String label = currencyLabel(context.nextRowCurrency());
                if (context.canUnlockNextRow(player)) {
                    lore.add("§a✔ " + label + ": §f" + context.nextRowCost());
                } else {
                    lore.add("§c✖ " + label + ": §f" + context.nextRowCost());
                }
            } else if ("None".equals(requiredRank)) {
                lore.add("§a✔ No rank required");
            } else if (context.canUnlockNextRow(player)) {
                lore.add("§a✔ Rank: §f" + requiredRank);
            } else {
                lore.add("§c✖ Rank: §f" + requiredRank);
            }

            lore.add("");

            if (!context.canUnlockNextRow(player)) {
                lore.add("§8Unlock unavailable");
            }
            else if (context.isUnlockArmed()) {
                lore.add("§e⚠ Click again to confirm unlock");
                lore.add("§7(This action cannot be undone)");
                lore.add("§8Right-click to cancel");
            }
            else {
                lore.add("§eClick to prepare unlock");
            }

            return lore;
        }

        /* =========================
           PAGE UNLOCK
           ========================= */

        int nextPage = context.page() + 1;

        String requiredRank = context.requiredRankForNextPage();
        if (requiredRank == null) requiredRank = "None";

        lore.add("§7Page Complete");
        lore.add("§7Next Page: §bPage " + nextPage);
        lore.add("");

        lore.add("§7Requirement:");
        if (nextPage >= 3) {
            String label = currencyLabel(context.nextPageCurrency());
            if (context.canUnlockNextPage(player)) {
                lore.add("§a✔ " + label + ": §f" + context.nextPageCost());
            } else {
                lore.add("§c✖ " + label + ": §f" + context.nextPageCost());
            }
        } else if ("None".equals(requiredRank)) {
            lore.add("§a✔ No rank required");
        } else if (context.canUnlockNextPage(player)) {
            lore.add("§a✔ Rank: §f" + requiredRank);
        } else {
            lore.add("§c✖ Rank: §f" + requiredRank);
        }

        lore.add("");

        if (!context.canUnlockNextPage(player)) {
            lore.add("§8Unlock unavailable");
        }
        else if (context.isUnlockArmed()) {
            lore.add("§e⚠ Click again to confirm page unlock");
            lore.add("§7(This action cannot be undone)");
            lore.add("§8Right-click to cancel");
        }
        else {
            lore.add("§eClick to prepare page unlock");
        }

        return lore;
    }

    private static String currencyLabel(me.mork.backpack.config.model.UnlockType type) {
        return switch (type) {
            case PEARL -> "Pearls";
            case SHELL -> "Shells";
            default -> "Currency";
        };
    }
}
