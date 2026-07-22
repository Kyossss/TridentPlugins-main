package me.mork.backpack.ui;

import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.config.model.UnlockType;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public interface BackpackContext {

    /* ========================= */
    /* === META === */
    /* ========================= */

    int page();
    BackpackConfig config();
    JavaPlugin plugin();

    /* ========================= */
    /* === TIERS / ROWS === */
    /* ========================= */

    int unlockedRows();
    int maxRows();

    boolean canUnlockNextRow(Player player);
    default boolean canUnlockNextRow(Player player, boolean notify) {
        return canUnlockNextRow(player);
    }
    void unlockRow(Player player, int row);

    String requiredRankForNextRow();
    UnlockType nextRowCurrency();
    int nextRowCost();

    /* ========================= */
    /* === PAGE UNLOCK === */
    /* ========================= */

    boolean canUnlockNextPage(Player player);
    default boolean canUnlockNextPage(Player player, boolean notify) {
        return canUnlockNextPage(player);
    }
    void unlockNextPage(Player player);

    String requiredRankForNextPage();
    UnlockType nextPageCurrency();
    int nextPageCost();

    /* ========================= */
    /* === CONFIRMATION STATE === */
    /* ========================= */

    boolean isUnlockArmed();
    void armUnlock();
    void clearUnlockArm();

    boolean isPurchaseInProgress();
    boolean beginPurchase();
    void endPurchase();

    /* ========================= */
    /* === UI === */
    /* ========================= */

    void refresh(Player player);
}
