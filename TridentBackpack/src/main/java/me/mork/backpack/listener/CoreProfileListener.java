package me.mork.backpack.listener;

import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.database.BackpackPageTable;
import me.mork.backpack.database.BackpackTierTable;
import me.mork.backpack.profile.BackpackProfileKeys;
import me.mork.backpack.profile.ProfileDataAccess;
import me.mork.backpack.state.BackpackPageState;
import me.mork.backpack.state.BackpackStorageState;
import me.mork.backpack.state.BackpackTierState;
import me.mork.backpack.storage.BackpackStorageRepository;
import me.mork.core.event.profile.TridentProfileLoadEvent;
import me.mork.core.event.profile.TridentProfileUnloadEvent;
import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.sql.Connection;
import java.util.UUID;
import java.util.logging.Logger;

public class CoreProfileListener implements Listener {

    private final BackpackConfig config;
    private final BackpackStorageRepository storageRepository;
    private final Connection connection;
    private final Logger logger;

    public CoreProfileListener(
            BackpackConfig config,
            BackpackStorageRepository storageRepository,
            Connection connection,
            Logger logger
    ) {
        this.config = config;
        this.storageRepository = storageRepository;
        this.connection = connection;
        this.logger = logger;
    }

    /* ========================= */
    /* === PROFILE LOAD === */
    /* ========================= */

    @EventHandler
    public void onProfileLoad(TridentProfileLoadEvent event) {

        TridentProfile profile = event.getProfile();
        UUID uuid = profile.getUuid();

        // ──────────────────────────────
        // Tier state (Page 1 must be ≥ 1)
        // ──────────────────────────────
        BackpackTierState tierState = new BackpackTierState();

        BackpackTierTable.loadAll(uuid, connection, logger)
                .forEach(tierState::setUnlockedTier);

        int pageOneTier = tierState.getUnlockedTier(1);
        tierState.setUnlockedTier(1, Math.max(1, pageOneTier));

        ProfileDataAccess.put(profile, BackpackProfileKeys.TIER_STATE, tierState);

        // ──────────────────────────────
        // Page state
        // ──────────────────────────────
        BackpackPageState pageState = new BackpackPageState();
        pageState.unlock(1);

        BackpackPageTable.loadAllUnlocked(uuid, connection, logger)
                .forEach(pageState::unlock);

        ProfileDataAccess.put(profile, BackpackProfileKeys.PAGE_STATE, pageState);
        if (config != null && config.isDebugUnlocks()) {
            logger.info(
                    "[BackpackUnlocks] load uuid=" + uuid
                            + " tiers=" + tierState.getAll()
                            + " pages=" + pageState.getAll()
            );
        }

        // ──────────────────────────────
        // Storage state (SQLite) — NEVER NULL
        // ──────────────────────────────
        BackpackStorageState storage =
                storageRepository.load(uuid);

        if (storage == null) {                       // ✅ FIX
            storage = new BackpackStorageState();
        }

        ProfileDataAccess.put(profile, BackpackProfileKeys.STORAGE_STATE, storage);
    }

    /* ========================= */
    /* === PROFILE UNLOAD === */
    /* ========================= */

    @EventHandler
    public void onProfileUnload(TridentProfileUnloadEvent event) {

        TridentProfile profile = event.getProfile();
        UUID uuid = profile.getUuid();

        // ──────────────────────────────
        // Save tier state
        // ──────────────────────────────
        BackpackTierState tierState =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.TIER_STATE,
                        BackpackTierState.class
                );

        if (tierState != null) {
            tierState.getAll().forEach(
                    (page, tier) ->
                            BackpackTierTable.save(uuid, page, tier, connection, logger)
            );
        }

        // ──────────────────────────────
        // Save page state
        // ──────────────────────────────
        BackpackPageState pageState =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.PAGE_STATE,
                        BackpackPageState.class
                );

        if (pageState != null) {
            pageState.getAll().forEach(
                    page -> BackpackPageTable.unlock(uuid, page, connection, logger)
            );
        }
        if (config != null && config.isDebugUnlocks()) {
            logger.info(
                    "[BackpackUnlocks] save uuid=" + uuid
                            + " tiers=" + (tierState != null ? tierState.getAll() : "{}")
                            + " pages=" + (pageState != null ? pageState.getAll() : "[]")
            );
        }

        // ──────────────────────────────
        // Save storage state (SQLite)
        // ──────────────────────────────
        BackpackStorageState storage =
                ProfileDataAccess.get(
                        profile,
                        BackpackProfileKeys.STORAGE_STATE,
                        BackpackStorageState.class
                );

        if (storage != null) {
            storageRepository.save(uuid, storage);
        }
    }
}
