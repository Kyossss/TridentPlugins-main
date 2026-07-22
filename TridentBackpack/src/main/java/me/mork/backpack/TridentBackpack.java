package me.mork.backpack;

import me.mork.backpack.api.BackpackService;
import me.mork.backpack.command.TridentBackpackCommand;
import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.config.BackpackConfigLoader;
import me.mork.backpack.database.BackpackPageTable;
import me.mork.backpack.database.BackpackTierTable;
import me.mork.backpack.gui.BackpackPageOneGUI;
import me.mork.backpack.listener.*;
import me.mork.backpack.nexo.NexoHook;
import me.mork.backpack.page.BackpackPageController;
import me.mork.backpack.page.BackpackPageControllerImpl;
import me.mork.backpack.service.BackpackServiceImpl;
import me.mork.backpack.storage.BackpackStorageRepository;
import me.mork.backpack.storage.BackpackStorageTable;
import me.mork.core.api.DatabaseProvider;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.command.TridentCommandModuleRegistry;
import me.mork.core.config.SafeConfigLoader;
import me.mork.core.hooks.TridentRanksHook;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

public final class TridentBackpack extends JavaPlugin {

    private BackpackServiceImpl backpackService;
    private BackpackConfig backpackConfig;
    private TridentCoreApi core;
    private BackpackStorageRepository storageRepository;
    private DatabaseProvider databaseProvider;
    private TridentBackpackCommand commandModule;

    @Override
    public void onEnable() {
        RegisteredServiceProvider<TridentCoreApi> coreProvider =
                Bukkit.getServicesManager().getRegistration(TridentCoreApi.class);
        if (coreProvider == null || coreProvider.getProvider() == null) {
            getLogger().severe("TridentCoreApi not found. Disabling TridentBackpack.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        this.core = coreProvider.getProvider();
        SafeConfigLoader.ensureAndMerge(this, "config.yml");

        DatabaseProvider database = core.databaseProvider();
        if (database == null || database.getConnection() == null) {
            getLogger().severe("TridentCoreApi database manager not found.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        this.databaseProvider = database;

        BackpackTierTable.init(database.getConnection());
        BackpackPageTable.init(database.getConnection());

        storageRepository = new BackpackStorageRepository(database.getConnection());
        new BackpackStorageTable(database.getConnection()).init();

        this.backpackConfig = BackpackConfigLoader.load(this);
        TridentCommandModuleRegistry commandRegistry =
                core.services().get(TridentCommandModuleRegistry.class);
        if (commandRegistry == null) {
            getLogger().severe("Trident command registry not available. Disabling TridentBackpack.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        this.commandModule = new TridentBackpackCommand(this, core, backpackConfig);
        commandRegistry.register(commandModule);

        BackpackPageOneGUI pageOneGUI =
                new BackpackPageOneGUI(backpackConfig, core);

        BackpackPageController pageController =
                new BackpackPageControllerImpl(
                        backpackConfig,
                        TridentRanksHook::isAtLeast,
                        pageOneGUI,
                        core,
                        this
                );

        this.backpackService =
                new BackpackServiceImpl(
                        backpackConfig,
                        pageController,
                        core
                );

        Bukkit.getServicesManager().register(
                BackpackService.class,
                backpackService,
                this,
                ServicePriority.Normal
        );

        Bukkit.getPluginManager().registerEvents(
                new BackpackInventoryListener(pageController, core),
                this
        );

        Bukkit.getPluginManager().registerEvents(
                new PageUnlockConfirmListener(pageController),
                this
        );

        Bukkit.getPluginManager().registerEvents(
                new BackpackInventoryCloseListener(core),
                this
        );

        Bukkit.getPluginManager().registerEvents(
                new CoreProfileListener(backpackConfig, storageRepository, database.getConnection(), getLogger()),
                this
        );
        new RankChangeListener(backpackService).register(this);

        NexoHook.init();

        Bukkit.getScheduler().runTaskLater(this, () -> {
            Plugin menu = Bukkit.getPluginManager().getPlugin("TridentMenu");
            if (menu == null) return;

            try {
                menu.getClass()
                        .getMethod("refreshServices")
                        .invoke(menu);
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }, 1L);

        getLogger().info("TridentBackpack enabled");
    }
    public void reloadBackpack() {

        // Reload raw config.yml
        reloadConfig();
        SafeConfigLoader.ensureAndMerge(this, "config.yml");

        // Rebuild BackpackConfig
        this.backpackConfig = BackpackConfigLoader.load(this);

        // Rebuild GUI
        BackpackPageOneGUI pageOneGUI =
                new BackpackPageOneGUI(backpackConfig, core);

        // Rebuild controller
        BackpackPageController pageController =
                new BackpackPageControllerImpl(
                        backpackConfig,
                        TridentRanksHook::isAtLeast,
                        pageOneGUI,
                        core,
                        this
                );

        BackpackServiceImpl previousService = this.backpackService;

        // Swap service
        this.backpackService =
                new BackpackServiceImpl(
                        backpackConfig,
                        pageController,
                        core
                );

        if (previousService != null) {
            Bukkit.getServicesManager().unregister(BackpackService.class, previousService);
        }

        // Re-register service (safe overwrite)
        Bukkit.getServicesManager().register(
                BackpackService.class,
                backpackService,
                this,
                ServicePriority.Normal
        );
        getLogger().info("[DEBUG] Core DB connection = "
                + (databaseProvider != null
                && databaseProvider.getConnection() != null));

        getLogger().info("[TridentBackpack] Reload complete.");
    }

    public BackpackStorageRepository storageRepository() {
        return storageRepository;
    }

    public TridentCoreApi core() {
        return core;
    }

    public BackpackServiceImpl backpackService() {
        return backpackService;
    }

    public void openBackpack(Player player) {
        if (backpackService != null) {
            backpackService.openBackpack(player);
        }
    }

    @Override
    public void onDisable() {
        if (backpackService != null) {
            Bukkit.getServicesManager().unregister(BackpackService.class, backpackService);
        }
        if (commandModule != null && core != null) {
            TridentCommandModuleRegistry commandRegistry =
                    core.services().get(TridentCommandModuleRegistry.class);
            if (commandRegistry != null) {
                commandRegistry.unregister(commandModule);
            }
        }
    }
}
