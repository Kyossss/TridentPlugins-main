package me.mork.backpack.config;

import me.mork.backpack.config.model.*;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;

public final class BackpackConfigLoader {

    private BackpackConfigLoader() {}

    public static BackpackConfig load(Plugin plugin) {

        // ❌ REMOVED: plugin.saveDefaultConfig();

        BackpackConfig config = new BackpackConfig();

        ConfigurationSection pagesSec =
                plugin.getConfig()
                        .getConfigurationSection("backpack.pages");

        if (pagesSec == null) {
            return config;
        }

        for (String pageKey : pagesSec.getKeys(false)) {

            int page = parseInt(
                    pageKey,
                    "Invalid page number: " + pageKey
            );

            ConfigurationSection pageSec =
                    pagesSec.getConfigurationSection(pageKey);

            if (pageSec == null) {
                throw new IllegalStateException(
                        "Missing page section for page " + page
                );
            }

            UnlockDefinition pageUnlock =
                    parseUnlock(
                            pageSec.getConfigurationSection("page-unlock")
                    );

            ConfigurationSection tierSec =
                    pageSec.getConfigurationSection("tiers");

            if (tierSec == null) {
                throw new IllegalStateException(
                        "Page " + page + " has no tiers defined"
                );
            }

            Map<Integer, TierDefinition> tiers = new HashMap<>();

            for (String tierKey : tierSec.getKeys(false)) {

                int tier = parseInt(
                        tierKey,
                        "Invalid tier number: " + tierKey +
                                " (page " + page + ")"
                );

                ConfigurationSection tSec =
                        tierSec.getConfigurationSection(tierKey);

                if (tSec == null) {
                    throw new IllegalStateException(
                            "Missing tier section: page "
                                    + page + ", tier " + tier
                    );
                }

                UnlockDefinition tierUnlock =
                        parseUnlock(
                                tSec.getConfigurationSection("unlock")
                        );

                ConfigurationSection featSec =
                        tSec.getConfigurationSection("features");

                if (featSec == null) {
                    throw new IllegalStateException(
                            "Tier " + tier + " on page "
                                    + page + " has no features section"
                    );
                }

                TierFeatures features = new TierFeatures(
                        featSec.getInt("slots"),
                        featSec.getBoolean("auto-pickup", false),
                        featSec.getBoolean("keep-on-death", false)
                );

                tiers.put(
                        tier,
                        new TierDefinition(tier, tierUnlock, features)
                );
            }

            config.addPage(
                    new PageDefinition(page, pageUnlock, tiers)
            );
        }

        // =========================
        // UI CONFIG
        // =========================

        ConfigurationSection ui =
                plugin.getConfig()
                        .getConfigurationSection("backpack.ui");

        if (ui == null) {
            return config;
        }

        config.setTitle(ui.getString("title"));

        ConfigurationSection locked =
                ui.getConfigurationSection("locked-slot");

        if (locked != null) {
            config.setLockedSlot(
                    parseMaterial(
                            locked.getString("material"),
                            Material.WHITE_STAINED_GLASS_PANE
                    ),
                    locked.getString("nexo")
            );
        }

        ConfigurationSection unlocked =
                ui.getConfigurationSection("unlocked-slot");

        if (unlocked != null) {
            config.setUnlockedSlot(
                    parseMaterial(
                            unlocked.getString("material"),
                            null
                    ),
                    unlocked.getString("nexo")
            );
        }

        ConfigurationSection unlockAnimation =
                ui.getConfigurationSection("unlock-animation");

        if (unlockAnimation != null) {
            config.setUnlockAnimation(
                    unlockAnimation.getBoolean("enabled", true),
                    unlockAnimation.getLong("slot-delay-ticks", 3L)
            );
        }

        ConfigurationSection prev =
                ui.getConfigurationSection("navigation.prev-page");

        if (prev != null) {
            config.setPrevPage(
                    parseMaterial(
                            prev.getString("material"),
                            Material.ARROW
                    ),
                    prev.getString("nexo")
            );
        }

        ConfigurationSection next =
                ui.getConfigurationSection("navigation.next-page");

        if (next != null) {
            config.setNextPage(
                    parseMaterial(
                            next.getString("material"),
                            Material.ARROW
                    ),
                    next.getString("nexo")
            );
        }

        ConfigurationSection tierProgress =
                ui.getConfigurationSection("tier-progress");

        if (tierProgress != null) {
            for (String key : tierProgress.getKeys(false)) {
                int tier = parseInt(
                        key,
                        "Invalid tier-progress key: " + key
                );
                config.setTierProgressNexo(
                        tier,
                        tierProgress.getString(key)
                );
            }
        }

        ConfigurationSection confirm =
                ui.getConfigurationSection("confirm");

        if (confirm != null) {

            config.setConfirmTitle(
                    confirm.getString("title")
            );

            ConfigurationSection yes =
                    confirm.getConfigurationSection("confirm-button");

            if (yes != null) {
                config.setConfirmButton(
                        parseMaterial(
                                yes.getString("material"),
                                Material.LIME_STAINED_GLASS_PANE
                        ),
                        yes.getString("nexo"),
                        yes.getString("name"),
                        yes.getStringList("lore")
                );
            }

            ConfigurationSection no =
                    confirm.getConfigurationSection("cancel-button");

            if (no != null) {
                config.setCancelButton(
                        parseMaterial(
                                no.getString("material"),
                                Material.RED_STAINED_GLASS_PANE
                        ),
                        no.getString("nexo"),
                        no.getString("name"),
                        no.getStringList("lore")
                );
            }
        }

        ConfigurationSection debug =
                plugin.getConfig()
                        .getConfigurationSection("backpack.debug");

        if (debug != null) {
            config.setDebugEconomyChecks(
                    debug.getBoolean("economy-checks", false)
            );
            config.setDebugStorage(
                    debug.getBoolean("storage", false)
            );
            config.setDebugUnlocks(
                    debug.getBoolean("unlocks", false)
            );
            config.setDebugUi(
                    debug.getBoolean("ui", false)
            );
        }

        return config;
    }

    // =========================
    // Helpers
    // =========================

    private static UnlockDefinition parseUnlock(ConfigurationSection sec) {
        if (sec == null) {
            return new UnlockDefinition(
                    UnlockType.FREE,
                    0,
                    null
            );
        }

        UnlockType type = UnlockType.valueOf(
                sec.getString("type", "FREE").toUpperCase()
        );

        int cost = sec.getInt("cost", 0);
        String rank = sec.getString("rank");

        return new UnlockDefinition(type, cost, rank);
    }

    private static Material parseMaterial(String value, Material fallback) {
        if (value == null) return fallback;

        try {
            return Material.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static int parseInt(String value, String errorMessage) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(errorMessage);
        }
    }
}
