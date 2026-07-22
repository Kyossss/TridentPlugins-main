package me.mork.backpack.ui;

import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.config.model.PageDefinition;
import me.mork.backpack.config.model.TierDefinition;
import me.mork.backpack.config.model.UnlockDefinition;
import me.mork.backpack.config.model.UnlockType;
import me.mork.backpack.economy.BackpackEconomy;
import me.mork.backpack.api.BackpackService;
import me.mork.backpack.profile.BackpackProfileKeys;
import me.mork.backpack.profile.ProfileDataAccess;
import me.mork.backpack.state.BackpackPageState;
import me.mork.backpack.state.BackpackTierState;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiPredicate;

public final class BackpackContextImpl implements BackpackContext {

    private final Player player;
    private final BackpackConfig config;
    private final JavaPlugin plugin;
    private final TridentCoreApi core;
    private final BiPredicate<UUID, String> rankCheck;
    private final int page;
    private Runnable refreshCallback;

    private boolean unlockArmed;
    private boolean purchaseInProgress;

    public BackpackContextImpl(
            Player player,
            int page,
            BackpackConfig config,
            JavaPlugin plugin,
            TridentCoreApi core,
            BiPredicate<UUID, String> rankCheck
    ) {
        this.player = Objects.requireNonNull(player, "player");
        this.page = page;
        this.config = Objects.requireNonNull(config, "config");
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.core = Objects.requireNonNull(core, "core");
        this.rankCheck = Objects.requireNonNull(rankCheck, "rankCheck");
    }

    private TridentProfile profile() {
        return core.getProfileLookup()
                .getProfile(player.getUniqueId());
    }

    /* ========================= */
    /* === UNLOCK ARM STATE === */
    /* ========================= */

    @Override
    public boolean isUnlockArmed() {
        return unlockArmed;
    }

    @Override
    public void armUnlock() {
        this.unlockArmed = true;
    }

    @Override
    public void clearUnlockArm() {
        this.unlockArmed = false;
    }

    @Override
    public boolean isPurchaseInProgress() {
        return purchaseInProgress;
    }

    @Override
    public boolean beginPurchase() {
        if (purchaseInProgress) {
            return false;
        }
        purchaseInProgress = true;
        return true;
    }

    @Override
    public void endPurchase() {
        purchaseInProgress = false;
    }

    /* ========================= */
    /* === META === */
    /* ========================= */

    @Override
    public int page() {
        return page;
    }

    @Override
    public BackpackConfig config() {
        return config;
    }

    @Override
    public JavaPlugin plugin() {
        return plugin;
    }

    /* ========================= */
    /* === ROWS / TIERS === */
    /* ========================= */
    public void setRefreshCallback(Runnable refreshCallback) {
        this.refreshCallback = refreshCallback;
    }

    @Override
    public int unlockedRows() {
        TridentProfile profile = profile();
        if (profile == null) return 1;

        BackpackTierState tiers =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.TIER_STATE,
                        BackpackTierState.class
                );

        // ✅ Row count semantics (row 1 is always unlocked)
        int unlocked = tiers != null
                ? Math.max(1, tiers.getUnlockedTier(page))
                : 1;

        return unlocked;
    }


    @Override
    public int maxRows() {
        PageDefinition def = config.getPage(page);
        return def != null ? def.getMaxTier() : 0;
    }

    @Override
    public String requiredRankForNextRow() {

        PageDefinition pageDef = config.getPage(page);
        if (pageDef == null) return "None";

        int nextTier = unlockedRows() + 1;

        if (nextTier > pageDef.getMaxTier()) {
            return "None";
        }

        UnlockDefinition unlock =
                pageDef.getTier(nextTier).getUnlock();

        if (unlock == null || unlock.getType() != UnlockType.RANK) {
            return "None";
        }

        String rank = unlock.getRank();
        return rank != null ? rank : "None";
    }

    @Override
    public UnlockType nextRowCurrency() {
        PageDefinition pageDef = config.getPage(page);
        if (pageDef == null) return UnlockType.FREE;

        int nextTier = unlockedRows() + 1;
        if (nextTier > pageDef.getMaxTier()) {
            return UnlockType.FREE;
        }

        TierDefinition tier = pageDef.getTier(nextTier);
        UnlockDefinition unlock =
                tier != null ? tier.getUnlock() : null;
        return unlock != null ? unlock.getType() : UnlockType.FREE;
    }

    @Override
    public int nextRowCost() {
        PageDefinition pageDef = config.getPage(page);
        if (pageDef == null) return 0;

        int nextTier = unlockedRows() + 1;
        if (nextTier > pageDef.getMaxTier()) {
            return 0;
        }

        TierDefinition tier = pageDef.getTier(nextTier);
        UnlockDefinition unlock =
                tier != null ? tier.getUnlock() : null;
        return unlock != null ? unlock.getCost() : 0;
    }


    @Override
    public boolean canUnlockNextRow(Player player) {
        return canUnlockNextRow(player, false);
    }

    @Override
    public boolean canUnlockNextRow(Player player, boolean notify) {

        if (unlockedRows() >= maxRows()) return false;

        PageDefinition def = config.getPage(page);
        if (def == null) return false;

        int nextRow = unlockedRows() + 1;

        UnlockDefinition unlock =
                def.getTier(nextRow).getUnlock();

        if (unlock == null) {
            return true;
        }

        if (unlock.getType() == UnlockType.RANK) {
            String requiredRank = unlock.getRank();
            if (requiredRank == null) return true;

            return rankCheck.test(
                    player.getUniqueId(),
                    requiredRank
            );
        }

        if (page < 3) {
            return true;
        }

        if (unlock.getType().isCurrency()) {
            return canAffordCurrency(
                    player,
                    unlock,
                    notify
            );
        }

        return true;
    }


    @Override
    public void unlockRow(Player player, int row) {
        TridentProfile profile = profile();
        if (profile == null) return;

        BackpackTierState tiers =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.TIER_STATE,
                        BackpackTierState.class
                );

        // 🔑 FIX: HARD GUARANTEE tier state exists
        if (tiers == null) {
            tiers = new BackpackTierState();
            ProfileDataAccess.put(profile, BackpackProfileKeys.TIER_STATE, tiers);
        }

        boolean requiresEconomy =
                page >= 3
                        && unlockRowRequiresCurrency(row);

        if (requiresEconomy) {
            UnlockDefinition unlock =
                    getRowUnlockDefinition(row);
            if (!withdrawCurrency(player, unlock)) {
                clearUnlockArm();
                endPurchase();
                return;
            }
        }

        tiers.setUnlockedTier(page, row);
        clearUnlockArm();
        if (requiresEconomy) {
            endPurchase();
        }
    }


    /* ========================= */
    /* === PAGE UNLOCK === */
    /* ========================= */

    @Override
    public boolean canUnlockNextPage(Player player) {
        return canUnlockNextPage(player, false);
    }

    @Override
    public boolean canUnlockNextPage(Player player, boolean notify) {
        PageDefinition next = config.getPage(page + 1);
        if (next == null) return false;

        if (page + 1 < 3) {
            return true;
        }

        UnlockDefinition unlock = next.getPageUnlock();
        if (unlock != null && unlock.getType().isCurrency()) {
            return canAffordCurrency(
                    player,
                    unlock,
                    notify
            );
        }

        return true;
    }

    @Override
    public String requiredRankForNextPage() {
        PageDefinition next = config.getPage(page + 1);
        if (next == null) return "None";

        String rank = next.getPageUnlock().getRequiredRank();
        return rank != null ? rank : "None";
    }


    @Override
    public void unlockNextPage(Player player) {
        TridentProfile profile = profile();
        if (profile == null) return;

        BackpackPageState pages =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.PAGE_STATE,
                        BackpackPageState.class
                );
        // 🔑 HARD GUARANTEE
        if (pages == null) {
            pages = new BackpackPageState();
            ProfileDataAccess.put(profile, BackpackProfileKeys.PAGE_STATE, pages);
        }

        PageDefinition next = config.getPage(page + 1);
        boolean requiresEconomy =
                next != null
                        && page + 1 >= 3
                        && next.getPageUnlock().getType().isCurrency();

        if (requiresEconomy) {
            if (!withdrawCurrency(player, next.getPageUnlock())) {
                clearUnlockArm();
                endPurchase();
                return;
            }
        }

        // 🔓 Unlock next page in state
        pages.unlock(page + 1);

        if (requiresEconomy) {
            BackpackTierState tiers =
                    ProfileDataAccess.get(
                            profile,
                            BackpackProfileKeys.TIER_STATE,
                            BackpackTierState.class
                    );
            if (tiers == null) {
                tiers = new BackpackTierState();
                ProfileDataAccess.put(
                        profile,
                        BackpackProfileKeys.TIER_STATE,
                        tiers
                );
            }
            tiers.setUnlockedTier(page + 1, 1);
        }

        clearUnlockArm();
        if (requiresEconomy) {
            endPurchase();
            BackpackService service = getBackpackService();
            if (service != null) {
                service.openBackpack(player, page + 1);
            }
        }

        // 🔑 IMPORTANT: force GUI to re-open using updated page state
        if (refreshCallback != null) {
            refreshCallback.run();
        }
    }


    @Override
    public UnlockType nextPageCurrency() {
        PageDefinition next = config.getPage(page + 1);
        return next != null
                ? next.getPageUnlock().getType()
                : UnlockType.FREE;
    }

    @Override
    public int nextPageCost() {
        PageDefinition next = config.getPage(page + 1);
        return next != null
                ? next.getPageUnlock().getCost()
                : 0;
    }

    private boolean unlockRowRequiresCurrency(int row) {
        UnlockDefinition unlock = getRowUnlockDefinition(row);
        return unlock != null && unlock.getType().isCurrency();
    }

    private UnlockDefinition getRowUnlockDefinition(int row) {
        PageDefinition def = config.getPage(page);
        if (def == null) return null;
        TierDefinition tier = def.getTier(row);
        return tier != null ? tier.getUnlock() : null;
    }

    private boolean canAffordCurrency(
            Player player,
            UnlockDefinition unlock,
            boolean notify
    ) {
        if (unlock == null || !unlock.getType().isCurrency()) {
            return true;
        }

        BackpackEconomy.BalanceResult balance =
                BackpackEconomy.getBalance(
                        core,
                        player.getUniqueId(),
                        currencyKey(unlock.getType())
                );
        if (config.isDebugEconomyChecks()) {
            plugin.getLogger().info(
                    "[BackpackEconomy] check player=" + player.getUniqueId()
                            + " currency=" + currencyKey(unlock.getType())
                            + " required=" + unlock.getCost()
                            + " balance=" + balance.balance()
                            + " available=" + balance.available()
            );
        }

        if (!balance.available()) {
            if (notify) {
                player.sendMessage(balance.message());
            }
            return false;
        }

        if (balance.balance() < unlock.getCost()) {
            if (notify) {
                player.sendMessage(
                        "§cYou need " + unlock.getCost() +
                                " " + currencyName(unlock.getType()) + "."
                );
            }
            return false;
        }

        return true;
    }

    private boolean withdrawCurrency(Player player, UnlockDefinition unlock) {
        if (unlock == null || !unlock.getType().isCurrency()) {
            return true;
        }

        BackpackEconomy.BalanceResult balance =
                BackpackEconomy.getBalance(
                        core,
                        player.getUniqueId(),
                        currencyKey(unlock.getType())
                );

        if (!balance.available()) {
            if (balance.message() != null) {
                player.sendMessage(balance.message());
            }
            return false;
        }

        if (balance.balance() < unlock.getCost()) {
            player.sendMessage(
                    "§cYou need " + unlock.getCost() +
                            " " + currencyName(unlock.getType()) + "."
            );
            return false;
        }

        BackpackEconomy.WithdrawResult result =
                BackpackEconomy.withdraw(
                        core,
                        player.getUniqueId(),
                        currencyKey(unlock.getType()),
                        unlock.getCost()
                );

        if (!result.success()) {
            if (result.message() != null) {
                player.sendMessage(result.message());
            }
            return false;
        }

        return true;
    }

    private BackpackService getBackpackService() {
        var registration =
                Bukkit.getServicesManager()
                        .getRegistration(BackpackService.class);
        if (registration == null) {
            return null;
        }
        return registration.getProvider();
    }

    private static String currencyKey(UnlockType type) {
        return type == UnlockType.PEARL ? "pearls" : "shells";
    }

    private static String currencyName(UnlockType type) {
        return type == UnlockType.PEARL ? "pearls" : "shells";
    }

    /* ========================= */
    /* === REFRESH === */
    /* ========================= */
    @Override
    public void refresh(Player player) {
        if (refreshCallback != null) {
            refreshCallback.run();
        }
    }
}
