package me.mork.core;

import me.mork.core.api.DatabaseProvider;
import me.mork.core.api.TridentCoreApi;
import me.mork.core.api.economy.EconomyService;
import me.mork.core.database.DatabaseManager;
import me.mork.core.economy.CoinsEngineEconomyService;
import me.mork.core.economy.FallbackEconomyService;
import me.mork.core.hook.HookManager;
import me.mork.core.lifecycle.PlaytimeTicker;
import me.mork.core.lifecycle.ProfileLookup;
import me.mork.core.lifecycle.ProfileManager;
import me.mork.core.command.TridentCommandDispatcher;
import me.mork.core.command.TridentCommandModuleRegistry;
import me.mork.core.service.ServiceRegistry;
import me.mork.core.util.AdvancementLockListener;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.ServicePriority;

public final class TridentCore extends JavaPlugin implements TridentCoreApi {

    private static TridentCore instance;

    private ProfileManager profileManager;
    private ServiceRegistry serviceRegistry;
    private DatabaseManager databaseManager;
    private HookManager hookManager;
    private PlaytimeTicker playtimeTicker;
    private TridentCommandModuleRegistry commandRegistry;
    private int economyRetryTask = -1;

    @Override
    public void onEnable() {
        instance = this;

        this.databaseManager = new DatabaseManager(this);
        this.serviceRegistry = new ServiceRegistry();
        this.commandRegistry = new TridentCommandModuleRegistry();
        this.profileManager = new ProfileManager(this);
        this.hookManager = new HookManager(this);

        databaseManager.init();
        profileManager.init();
        hookManager.init();
        serviceRegistry.register(TridentCommandModuleRegistry.class, commandRegistry);
        registerEconomyService();
        Bukkit.getPluginManager().registerEvents(new EconomyEnableListener(), this);
        this.playtimeTicker = new PlaytimeTicker(this, profileManager);
        this.playtimeTicker.start();
        Bukkit.getServicesManager().register(TridentCoreApi.class, this, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(
                new AdvancementLockListener(),
                this
        );
        if (getCommand("trident") != null) {
            TridentCommandDispatcher dispatcher = new TridentCommandDispatcher(commandRegistry);
            getCommand("trident").setExecutor(dispatcher);
            getCommand("trident").setTabCompleter(dispatcher);
        } else {
            getLogger().severe("Command 'trident' is missing from plugin.yml.");
        }

        getLogger().info("TridentCore enabled");
    }

    @Override
    public void onDisable() {
        profileManager.shutdown();
        databaseManager.shutdown();
        if (economyRetryTask != -1) {
            Bukkit.getScheduler().cancelTask(economyRetryTask);
            economyRetryTask = -1;
        }
        Bukkit.getServicesManager().unregister(TridentCoreApi.class, this);
        getLogger().info("TridentCore disabled");
    }

    /**
     * @deprecated Prefer {@link #getApi()} for a stable API surface.
     */
    @Deprecated
    public static TridentCore get() {
        return instance;
    }

    /* ========================= */
    /* === Public APIs === */
    /* ========================= */

    public static TridentCoreApi getApi() {
        return instance;
    }

    @Override
    public ProfileLookup getProfileLookup() {
        return profileManager;
    }

    @Override
    public EconomyService economy() {
        return serviceRegistry.get(EconomyService.class);
    }

    @Override
    public ServiceRegistry services() {
        return serviceRegistry;
    }

    /**
     * @deprecated Prefer {@link #databaseProvider()} to avoid relying on internals.
     */
    @Deprecated
    public DatabaseManager database() {
        return databaseManager;
    }

    @Override
    public DatabaseProvider databaseProvider() {
        return databaseManager;
    }

    private void registerEconomyService() {
        EconomyService current = serviceRegistry.get(EconomyService.class);
        if (isCoinsEngineAvailable()) {
            if (current instanceof CoinsEngineEconomyService) {
                return;
            }
            EconomyService service = null;
            try {
                service = CoinsEngineEconomyService.create(getLogger());
                serviceRegistry.register(EconomyService.class, service);
                getLogger().info(current == null
                        ? "Economy provider = CoinsEngine"
                        : "Economy provider upgraded to CoinsEngine");
                if (economyRetryTask != -1) {
                    Bukkit.getScheduler().cancelTask(economyRetryTask);
                    economyRetryTask = -1;
                }
                return;
            } catch (Throwable ex) {
                getLogger().warning("CoinsEngine detected but API initialization failed; using fallback economy.");
            }
        }

        if (!(current instanceof FallbackEconomyService)) {
            serviceRegistry.register(EconomyService.class, new FallbackEconomyService());
            getLogger().warning("Economy provider = Fallback");
        }

        if (economyRetryTask == -1) {
            economyRetryTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(
                    this,
                    this::registerEconomyService,
                    40L,
                    100L
            );
            getLogger().info("CoinsEngine is not ready yet; fallback economy registered temporarily and retry task started.");
        }
    }

    private boolean isCoinsEngineAvailable() {
        if (!isNightExpressEconomyPluginPresent()) {
            return false;
        }

        Plugin nightCore = Bukkit.getPluginManager().getPlugin("nightcore");
        if (nightCore == null) {
            nightCore = Bukkit.getPluginManager().getPlugin("NightCore");
        }
        if (nightCore == null || !nightCore.isEnabled()) {
            return false;
        }

        try {
            Class.forName(
                    "su.nightexpress.coinsengine.api.CoinsEngineAPI",
                    false,
                    getClass().getClassLoader()
            );
            return true;
        } catch (ClassNotFoundException | LinkageError ex) {
            return false;
        }
    }

    /**
     * ExcellentEconomy is the rebranded CoinsEngine; same API package on supported builds.
     */
    private boolean isNightExpressEconomyPluginPresent() {
        Plugin coinsEngine = Bukkit.getPluginManager().getPlugin("CoinsEngine");
        Plugin excellentEconomy = Bukkit.getPluginManager().getPlugin("ExcellentEconomy");
        return (coinsEngine != null && coinsEngine.isEnabled())
                || (excellentEconomy != null && excellentEconomy.isEnabled());
    }

    private final class EconomyEnableListener implements Listener {
        @EventHandler
        public void onPluginEnable(PluginEnableEvent event) {
            String name = event.getPlugin().getName();
            if ("CoinsEngine".equalsIgnoreCase(name)
                    || "ExcellentEconomy".equalsIgnoreCase(name)
                    || "nightcore".equalsIgnoreCase(name)) {
                registerEconomyService();
            }
        }
    }
}
