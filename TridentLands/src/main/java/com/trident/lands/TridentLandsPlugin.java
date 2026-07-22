package com.trident.lands;

import com.trident.lands.api.DefaultLand;
import com.trident.lands.api.TridentLandsAPI;
import com.trident.lands.backup.BackupService;
import com.trident.lands.command.LandsCommand;
import com.trident.lands.config.ConfigManager;
import com.trident.lands.config.ConfigValidationService;
import com.trident.lands.gui.AdminGuiService;
import com.trident.lands.gui.AchievementGuiService;
import com.trident.lands.gui.ClaimMapGuiService;
import com.trident.lands.gui.ClaimSettingsGuiService;
import com.trident.lands.gui.ClaimUpgradeGuiService;
import com.trident.lands.gui.GuiConfigManager;
import com.trident.lands.gui.GuiSessionRegistry;
import com.trident.lands.lang.LangService;
import com.trident.lands.listener.AntiGriefListener;
import com.trident.lands.listener.ClaimFlagListener;
import com.trident.lands.listener.ClaimMapSyncListener;
import com.trident.lands.listener.AdminInspectListener;
import com.trident.lands.listener.AutoClaimListener;
import com.trident.lands.listener.ClaimMovementListener;
import com.trident.lands.listener.GuiListener;
import com.trident.lands.listener.ProtectionListener;
import com.trident.lands.map.MapIntegrationService;
import com.trident.lands.metrics.DiagnosticsService;
import com.trident.lands.migration.MigrationManager;
import com.trident.lands.migration.steps.V1InitialMetadataMigration;
import com.trident.lands.permission.PermissionDocsService;
import com.trident.lands.service.AchievementService;
import com.trident.lands.service.AntiGriefService;
import com.trident.lands.service.BorderVisualizationService;
import com.trident.lands.service.ClaimPowerService;
import com.trident.lands.service.ClaimManager;
import com.trident.lands.service.ClaimFlagService;
import com.trident.lands.service.ClaimLogService;
import com.trident.lands.service.ClaimTaxService;
import com.trident.lands.service.ClaimUpgradeService;
import com.trident.lands.service.EconomyService;
import com.trident.lands.service.LandAllianceService;
import com.trident.lands.service.LandEventService;
import com.trident.lands.service.MarketplaceService;
import com.trident.lands.service.PermissionService;
import com.trident.lands.service.ProtectionService;
import com.trident.lands.service.TeleportService;
import com.trident.lands.storage.Database;
import com.trident.lands.storage.DatabaseType;
import com.trident.lands.storage.achievement.AchievementRepository;
import com.trident.lands.storage.achievement.JdbcAchievementRepository;
import com.trident.lands.storage.alliance.AllianceRepository;
import com.trident.lands.storage.alliance.JdbcAllianceRepository;
import com.trident.lands.storage.antigrief.AntiGriefLogRepository;
import com.trident.lands.storage.antigrief.JdbcAntiGriefLogRepository;
import com.trident.lands.storage.claim.ClaimRepository;
import com.trident.lands.storage.claim.MysqlClaimRepository;
import com.trident.lands.storage.claim.SqliteClaimRepository;
import com.trident.lands.storage.flag.ClaimFlagRepository;
import com.trident.lands.storage.flag.JdbcClaimFlagRepository;
import com.trident.lands.storage.log.ClaimLogRepository;
import com.trident.lands.storage.log.JdbcClaimLogRepository;
import com.trident.lands.storage.market.JdbcMarketplaceRepository;
import com.trident.lands.storage.market.MarketplaceRepository;
import com.trident.lands.storage.snapshot.ClaimSnapshotService;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class TridentLandsPlugin extends JavaPlugin {

    private ExecutorService asyncExecutor;
    private ScheduledExecutorService schedulerExecutor;
    private Database database;

    private ConfigManager configManager;
    private ClaimManager claimManager;
    private ClaimFlagService claimFlagService;
    private ClaimUpgradeService claimUpgradeService;
    private ClaimTaxService claimTaxService;
    private ClaimLogService claimLogService;
    private LandAllianceService allianceService;
    private AntiGriefService antiGriefService;
    private AchievementService achievementService;
    private LangService langService;
    private BackupService backupService;
    private DiagnosticsService diagnosticsService;
    private ClaimPowerService claimPowerService;
    private LandEventService landEventService;
    private MarketplaceService marketplaceService;
    private MapIntegrationService mapIntegrationService;
    private ClaimSnapshotService claimSnapshotService;
    private ProtectionService protectionService;
    private TeleportService teleportService;
    private BorderVisualizationService borderVisualizationService;
    private AdminGuiService adminGuiService;
    private AchievementGuiService achievementGuiService;
    private ClaimSettingsGuiService claimSettingsGuiService;
    private ClaimUpgradeGuiService claimUpgradeGuiService;
    private ClaimMapGuiService claimMapGuiService;
    private ClaimMovementListener claimMovementListener;
    private AutoClaimListener autoClaimListener;
    private ProtectionListener protectionListener;

    @Override
    public void onEnable() {
        getLogger().info("========== TridentLands Boot ==========");
        this.asyncExecutor = Executors.newFixedThreadPool(4);
        this.schedulerExecutor = Executors.newSingleThreadScheduledExecutor();
        this.configManager = new ConfigManager(this);
        new ConfigValidationService(this).validate();

        this.database = new Database(this, configManager.current().database());
        new MigrationManager(this, database.dataSource(), java.util.List.of(
                new V1InitialMetadataMigration()
        )).runMigrations();
        ClaimRepository claimRepository = database.type() == DatabaseType.MYSQL
                ? new MysqlClaimRepository(database.dataSource(), asyncExecutor)
                : new SqliteClaimRepository(database.dataSource(), asyncExecutor);
        ClaimFlagRepository claimFlagRepository = new JdbcClaimFlagRepository(database.dataSource(), asyncExecutor);
        ClaimLogRepository claimLogRepository = new JdbcClaimLogRepository(database.dataSource(), asyncExecutor);
        MarketplaceRepository marketplaceRepository = new JdbcMarketplaceRepository(database.dataSource(), asyncExecutor);
        AllianceRepository allianceRepository = new JdbcAllianceRepository(database.dataSource(), asyncExecutor);
        AntiGriefLogRepository antiGriefLogRepository = new JdbcAntiGriefLogRepository(database.dataSource(), asyncExecutor);
        AchievementRepository achievementRepository = new JdbcAchievementRepository(database.dataSource(), asyncExecutor);

        EconomyService economyService = new EconomyService(this, configManager.current());
        this.claimManager = new ClaimManager(
                claimRepository,
                new PermissionService(),
                economyService,
                configManager.current(),
                this
        );
        this.claimFlagService = new ClaimFlagService(claimFlagRepository, configManager.current());
        this.claimLogService = new ClaimLogService(claimLogRepository);
        this.claimUpgradeService = new ClaimUpgradeService(economyService, claimRepository, configManager.current());
        this.marketplaceService = new MarketplaceService(marketplaceRepository, economyService, configManager.current());
        this.allianceService = new LandAllianceService(allianceRepository);
        this.antiGriefService = new AntiGriefService(antiGriefLogRepository, configManager.current());
        this.achievementService = new AchievementService(achievementRepository);
        this.landEventService = new LandEventService(configManager.current());
        this.langService = new LangService(this);
        this.langService.reload(configManager.current().lang().defaultLang());
        this.protectionService = new ProtectionService();
        this.teleportService = new TeleportService(this, configManager.current());
        this.borderVisualizationService = new BorderVisualizationService(this, configManager.current());
        this.claimTaxService = new ClaimTaxService(this, claimManager, claimRepository, economyService, configManager.current());
        this.claimPowerService = new ClaimPowerService(this, claimManager, configManager.current());
        this.mapIntegrationService = new MapIntegrationService(this, asyncExecutor, configManager.current());
        this.claimSnapshotService = new ClaimSnapshotService(this, asyncExecutor);
        this.backupService = new BackupService(this, database, configManager.current());
        claimManager.bindAllianceService(allianceService);
        claimManager.bindPowerService(claimPowerService);
        claimManager.bindEventService(landEventService);
        this.diagnosticsService = new DiagnosticsService(
                claimManager,
                database,
                borderVisualizationService,
                claimTaxService,
                marketplaceRepository
        );

        GuiConfigManager guiConfigManager = new GuiConfigManager(this);
        GuiSessionRegistry guiSessionRegistry = new GuiSessionRegistry();
        this.adminGuiService = new AdminGuiService(this, configManager, guiConfigManager, guiSessionRegistry);
        this.claimSettingsGuiService = new ClaimSettingsGuiService(guiConfigManager, guiSessionRegistry, claimManager, claimFlagService, configManager);
        this.claimUpgradeGuiService = new ClaimUpgradeGuiService(guiConfigManager, guiSessionRegistry, claimManager, claimUpgradeService);
        this.claimMapGuiService = new ClaimMapGuiService(this, guiSessionRegistry, claimManager);
        this.achievementGuiService = new AchievementGuiService(achievementService);

        this.claimMovementListener = new ClaimMovementListener(claimManager, claimLogService, configManager.current());
        this.autoClaimListener = new AutoClaimListener(claimManager, configManager.current());
        this.protectionListener = new ProtectionListener(claimManager, protectionService, claimFlagService, claimLogService, configManager.current());
        new PermissionDocsService(this).generate();

        registerCommand();
        registerListeners(guiSessionRegistry);
        claimManager.initialize()
                .thenCompose(ignored -> claimFlagService.initialize())
                .thenCompose(ignored -> claimLogService.initialize())
                .thenCompose(ignored -> marketplaceService.initialize())
                .thenCompose(ignored -> allianceService.initialize(claimManager.allClaims()))
                .thenCompose(ignored -> antiGriefService.initialize())
                .thenCompose(ignored -> achievementService.initialize())
                .thenRun(() -> {
                    mapIntegrationService.initialize();
                    claimManager.allClaims().forEach(claim -> {
                        claimFlagService.applyDefaults(claim);
                        claimFlagService.loadFlags(claim);
                    });
                    claimTaxService.start();
                    claimPowerService.start();
                    scheduleAutoBackups();
                    TridentLandsAPI.bind(new TridentLandsAPI.TridentLandsApiProvider() {
                        @Override
                        public com.trident.lands.api.Land getLandAt(org.bukkit.Location location) {
                            return claimManager.getClaimAt(location)
                                    .map(claim -> new DefaultLand(claim, claimManager, claimFlagService))
                                    .orElse(null);
                        }

                        @Override
                        public com.trident.lands.api.ClaimService claimService() {
                            return claimManager;
                        }

                        @Override
                        public com.trident.lands.api.FlagService flagService() {
                            return claimFlagService;
                        }

                        @Override
                        public com.trident.lands.api.AllianceService allianceService() {
                            return allianceService;
                        }
                    });
                    getLogger().info("TridentLands enabled. Loaded " + claimManager.totalClaims() + " claims.");
                    getLogger().info("Integrations: Vault=" + economyService.isAvailable() + ", Dynmap=" + configManager.current().map().dynmap().enabled() + ", BlueMap=" + configManager.current().map().bluemap().enabled());
                })
                .exceptionally(ex -> {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    getLogger().severe("TridentLands failed to finish async startup: " + cause.getMessage());
                    cause.printStackTrace();
                    getServer().getPluginManager().disablePlugin(this);
                    return null;
                });
    }

    @Override
    public void onDisable() {
        if (asyncExecutor != null) {
            asyncExecutor.shutdown();
            try {
                if (!asyncExecutor.awaitTermination(15, TimeUnit.SECONDS)) {
                    asyncExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                asyncExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        if (schedulerExecutor != null) {
            schedulerExecutor.shutdown();
            try {
                if (!schedulerExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    schedulerExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                schedulerExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        if (database != null) {
            database.close();
        }
        if (claimTaxService != null) {
            claimTaxService.stop();
        }
        if (claimPowerService != null) {
            claimPowerService.stop();
        }
    }

    public void reloadAll() {
        configManager.reload();
        adminGuiService.reload();
        claimManager.updateConfig(configManager.current());
        claimFlagService.updateConfig(configManager.current());
        claimUpgradeService.updateConfig(configManager.current());
        marketplaceService.updateConfig(configManager.current());
        claimTaxService.updateConfig(configManager.current());
        claimPowerService.updateConfig(configManager.current());
        antiGriefService.updateConfig(configManager.current());
        landEventService.updateConfig(configManager.current());
        mapIntegrationService.updateConfig(configManager.current());
        backupService.updateConfig(configManager.current());
        langService.reload(configManager.current().lang().defaultLang());
        claimTaxService.start();
        claimPowerService.start();
        teleportService.updateConfig(configManager.current());
        borderVisualizationService.updateConfig(configManager.current());
        claimMovementListener.updateConfig(configManager.current());
        autoClaimListener.updateConfig(configManager.current());
        protectionListener.updateConfig(configManager.current());
    }

    private void registerCommand() {
        LandsCommand landsCommand = new LandsCommand(
                claimManager,
                borderVisualizationService,
                teleportService,
                protectionService,
                adminGuiService,
                claimSettingsGuiService,
                claimUpgradeGuiService,
                claimMapGuiService,
                marketplaceService,
                claimLogService,
                allianceService,
                claimSnapshotService,
                achievementGuiService,
                achievementService,
                landEventService,
                configManager,
                backupService,
                diagnosticsService,
                langService,
                () -> configManager.current().map().size(),
                this::reloadAll,
                this
        );
        PluginCommand command = getCommand("lands");
        if (command == null) {
            throw new IllegalStateException("lands command missing from plugin.yml");
        }
        command.setExecutor(landsCommand);
        command.setTabCompleter(landsCommand);
    }

    private void registerListeners(GuiSessionRegistry guiSessionRegistry) {
        Bukkit.getPluginManager().registerEvents(new GuiListener(guiSessionRegistry), this);
        Bukkit.getPluginManager().registerEvents(claimMovementListener, this);
        Bukkit.getPluginManager().registerEvents(autoClaimListener, this);
        Bukkit.getPluginManager().registerEvents(protectionListener, this);
        Bukkit.getPluginManager().registerEvents(new ClaimFlagListener(claimManager, claimFlagService), this);
        Bukkit.getPluginManager().registerEvents(new AntiGriefListener(antiGriefService), this);
        Bukkit.getPluginManager().registerEvents(new ClaimMapSyncListener(mapIntegrationService), this);
        Bukkit.getPluginManager().registerEvents(new AdminInspectListener(claimManager, protectionService), this);
    }

    private void scheduleAutoBackups() {
        int hours = configManager.current().backup().autoHours();
        if (hours <= 0) {
            return;
        }
        schedulerExecutor.scheduleAtFixedRate(() -> {
            try {
                backupService.createBackup();
            } catch (Exception e) {
                getLogger().warning("Auto backup failed: " + e.getMessage());
            }
        }, hours, hours, TimeUnit.HOURS);
    }
}
