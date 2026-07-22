package me.mork.backpack.service;

import me.mork.backpack.api.BackpackService;
import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.profile.BackpackProfileKeys;
import me.mork.backpack.profile.ProfileDataAccess;
import me.mork.backpack.state.BackpackTierState;
import me.mork.backpack.page.BackpackPageController;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.entity.Player;

public final class BackpackServiceImpl implements BackpackService {

    private final BackpackConfig config;
    private final BackpackPageController pageController;
    private final TridentCoreApi core;

    public BackpackServiceImpl(
            BackpackConfig config,
            BackpackPageController pageController,
            TridentCoreApi core
    ) {
        this.config = config;
        this.pageController = pageController;
        this.core = core;
    }

    @Override
    public void openBackpack(Player player) {
        if (player == null) return;

        try {
            pageController.openPage(player, 1);
        } catch (Throwable t) {
            // 🔒 NEVER let UI errors escape into TridentMenu reflection
            t.printStackTrace();
            player.sendMessage("§cAn error occurred opening your backpack.");
        }
    }


    @Override
    public void openBackpack(Player player, int page) {
        if (player == null) return;

        try {
            pageController.openPage(player, page);
        } catch (Throwable t) {
            t.printStackTrace();
            player.sendMessage("§cAn error occurred opening your backpack page.");
        }
    }


    @Override
    public int getUnlockedTier(Player player, int page) {

        if (player == null) return 0;

        TridentProfile profile =
                core.getProfileLookup()
                        .getProfile(player.getUniqueId());

        if (profile == null) return 0;

        BackpackTierState tierState =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.TIER_STATE,
                        BackpackTierState.class
                );

        if (tierState == null) return 0;

        return tierState.getUnlockedTier(page);
    }
}
