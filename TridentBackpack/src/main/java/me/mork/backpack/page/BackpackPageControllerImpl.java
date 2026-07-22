package me.mork.backpack.page;

import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.config.model.PageDefinition;
import me.mork.backpack.gui.BackpackPageFiveGUI;
import me.mork.backpack.gui.BackpackPageFourGUI;
import me.mork.backpack.gui.BackpackPageOneGUI;
import me.mork.backpack.gui.BackpackPageThreeGUI;
import me.mork.backpack.gui.BackpackPageTwoGUI;
import me.mork.backpack.profile.BackpackProfileKeys;
import me.mork.backpack.profile.ProfileDataAccess;
import me.mork.backpack.state.BackpackPageState;
import me.mork.backpack.state.BackpackTierState;
import me.mork.backpack.ui.BackpackContext;
import me.mork.backpack.ui.BackpackContextImpl;
import me.mork.backpack.ui.BackpackContextRegistry;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiPredicate;

public final class BackpackPageControllerImpl
        implements BackpackPageController {

    private final BackpackConfig config;
    private final BiPredicate<UUID, String> rankCheck;
    private final BackpackPageOneGUI pageOneGUI;
    private final BackpackPageTwoGUI pageTwoGUI;
    private final BackpackPageThreeGUI pageThreeGUI;
    private final BackpackPageFourGUI pageFourGUI;
    private final BackpackPageFiveGUI pageFiveGUI;
    private final TridentCoreApi core;
    private final JavaPlugin plugin;

    public BackpackPageControllerImpl(
            BackpackConfig config,
            BiPredicate<UUID, String> rankCheck,
            BackpackPageOneGUI pageOneGUI,
            TridentCoreApi core,
            JavaPlugin plugin
    ) {
        this.config = Objects.requireNonNull(config, "config cannot be null");
        this.rankCheck = Objects.requireNonNull(rankCheck, "rankCheck cannot be null");
        this.pageOneGUI = Objects.requireNonNull(pageOneGUI, "pageOneGUI cannot be null");
        this.core = Objects.requireNonNull(core, "core cannot be null");
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.pageTwoGUI = new BackpackPageTwoGUI(config, core);
        this.pageThreeGUI = new BackpackPageThreeGUI(config, core);
        this.pageFourGUI = new BackpackPageFourGUI(config, core);
        this.pageFiveGUI = new BackpackPageFiveGUI(config, core);
    }

    @Override
    public void openPage(Player player, int page) {

        if (player == null || page < 1) return;

        TridentProfile profile =
                core.getProfileLookup()
                        .getProfile(player.getUniqueId());

        if (profile == null) {
            player.sendMessage("§7Your profile is still loading.");
            return;
        }

        BackpackPageState pageState =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.PAGE_STATE,
                        BackpackPageState.class
                );

        BackpackTierState tierState =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.TIER_STATE,
                        BackpackTierState.class
                );

        // ──────────────────────────────
        // PAGE 1 FALLBACK (SAFE)
        // ──────────────────────────────
        if (page != 1) {

            if (pageState == null || tierState == null) {
                player.sendMessage("§cBackpack data not ready.");
                return;
            }

            if (!pageState.isUnlocked(page)) {
                player.sendMessage("§cThis page is locked.");
                return;
            }
        }

        PageDefinition def = config.getPage(page);
        if (def == null) {
            player.sendMessage("§cThis page does not exist.");
            return;
        }

        // ──────────────────────────────
        // CONTEXT + GUI
        // ──────────────────────────────
        BackpackContext context =
                new BackpackContextImpl(
                        player,
                        page,
                        config,
                        plugin,
                        core,
                        rankCheck
                );

        BackpackContextRegistry.register(
                player.getUniqueId(),
                context
        );
        Bukkit.getLogger().info("[DEBUG] openGui() called for page " + page);
        openGui(player, page, context);
    }


    @Override
    public void nextPage(Player player, int currentPage) {
        openPage(player, currentPage + 1);
    }

    @Override
    public void previousPage(Player player, int currentPage) {
        openPage(player, currentPage - 1);
    }

    /* ========================= */
    /* === GUI ROUTER === */
    /* ========================= */

    private void openGui(
            Player player,
            int page,
            BackpackContext context
    ) {
        // Page 1 is ALWAYS available
        if (page == 1) {
            pageOneGUI.open(player, context);
            return;
        }

        // Check page unlock state
        TridentProfile profile = core.getProfileLookup()
                .getProfile(player.getUniqueId());

        if (profile == null) {
            player.sendMessage("§cProfile not loaded.");
            return;
        }

        BackpackPageState pages =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.PAGE_STATE,
                        BackpackPageState.class
                );

        boolean unlocked =
                pages != null && pages.isUnlocked(page);

        if (!unlocked) {
            player.sendMessage("§cThis page is not available yet.");
            return;
        }

        // ✅ Route unlocked pages
        switch (page) {
            case 2 -> pageTwoGUI.open(player, context);
            case 3 -> pageThreeGUI.open(player, context);
            case 4 -> pageFourGUI.open(player, context);
            case 5 -> pageFiveGUI.open(player, context);
            default -> player.sendMessage("§cThis page is not implemented yet.");
        }
    }
}
