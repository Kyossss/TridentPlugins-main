package me.mork.trident.ranks;

import me.mork.core.api.TridentCoreApi;
import me.mork.core.api.command.TridentCommandModule;
import me.mork.core.command.TridentCommandModuleRegistry;
import me.mork.core.config.SafeConfigLoader;
import me.mork.trident.ranks.command.TitlesCommand;
import me.mork.trident.ranks.command.TridentRanksCommand;
import me.mork.trident.ranks.config.Configs;
import me.mork.trident.ranks.data.PlayerDataStore;
import me.mork.trident.ranks.gui.GuiListener;
import me.mork.trident.ranks.gui.LeaderboardsGui;
import me.mork.trident.ranks.gui.PlayerRanksGui;
import me.mork.trident.ranks.gui.TitlesGui;
import me.mork.trident.ranks.leaderboard.AjLeaderboardAdapter;
import me.mork.trident.ranks.placeholders.TridentRanksExpansion;
import me.mork.trident.ranks.service.ConfirmService;
import me.mork.trident.ranks.service.RankService;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.net.URL;
import java.util.Objects;

public class TridentRanks extends JavaPlugin {

    private Configs configs;
    private PlayerDataStore dataStore;
    private RankService rankService;
    private ConfirmService confirmService;
    private PlayerRanksGui playerRanksGui;
    private LeaderboardsGui leaderboardsGui;
    private TitlesGui titlesGui;
    private final RanksBridge ranksBridge = new RanksBridge();
    private TridentCoreApi coreApi;
    private TridentCommandModule commandModule;

    @Override
    public void onEnable() {
        logStartupBuildInfo();

        SafeConfigLoader.ensureAndMerge(this, "config.yml");
        SafeConfigLoader.ensureAndMerge(this, "ranks.yml");
        SafeConfigLoader.ensureAndMerge(this, "titles.yml");
        SafeConfigLoader.ensureAndMerge(this, "leaderboards.yml");
        reloadConfig();

        this.configs = new Configs(this);
        this.dataStore = new PlayerDataStore(this);
        this.confirmService = new ConfirmService(this);

        AjLeaderboardAdapter leaderboardAdapter = new AjLeaderboardAdapter(this, configs.general());
        this.rankService = new RankService(this, configs, dataStore, leaderboardAdapter);

        this.titlesGui = new TitlesGui(configs, rankService, confirmService);
        this.leaderboardsGui = new LeaderboardsGui(configs, rankService, confirmService);
        this.playerRanksGui = new PlayerRanksGui(this, configs, rankService, confirmService, titlesGui, leaderboardsGui);
        rankService.setPlayerRanksGui(playerRanksGui);
        titlesGui.setPlayerRanksGui(playerRanksGui);
        leaderboardsGui.setPlayerRanksGui(playerRanksGui);

        Bukkit.getPluginManager().registerEvents(new GuiListener(playerRanksGui, leaderboardsGui, titlesGui), this);
        Bukkit.getPluginManager().registerEvents(rankService, this);

        TridentRanksCommand ranksCommand = new TridentRanksCommand(this, rankService);
        Objects.requireNonNull(getCommand("tridentranks")).setExecutor(ranksCommand);
        Objects.requireNonNull(getCommand("tridentranks")).setTabCompleter(ranksCommand);
        this.coreApi = loadCoreApi();
        if (coreApi != null) {
            TridentCommandModuleRegistry commandRegistry = coreApi.services().get(TridentCommandModuleRegistry.class);
            if (commandRegistry != null) {
                this.commandModule = new TridentRanksCommandModule(this, rankService);
                commandRegistry.register(commandModule);
            }
        }
        Objects.requireNonNull(getCommand("titles")).setExecutor(new TitlesCommand(titlesGui));

        rankService.start();
        Bukkit.getServicesManager().register(
                me.mork.trident.ranks.api.TridentRankApi.class,
                rankService,
                this,
                ServicePriority.Normal
        );
        getLogger().info("[TridentRanks] Ranks bridge available via getRanksBridge().");
        registerPlaceholders();
    }

    @Override
    public void onDisable() {
        if (commandModule != null && coreApi != null) {
            TridentCommandModuleRegistry commandRegistry = coreApi.services().get(TridentCommandModuleRegistry.class);
            if (commandRegistry != null) {
                commandRegistry.unregister(commandModule);
            }
        }
        if (rankService != null) {
            Bukkit.getServicesManager().unregister(
                    me.mork.trident.ranks.api.TridentRankApi.class,
                    rankService
            );
        }
        if (rankService != null) {
            rankService.stop();
        } else if (dataStore != null) {
            dataStore.flushSync();
        }
    }


    /**
     * Stable reflection bridge for external plugins.
     */
    public Object getRanksBridge() {
        return ranksBridge;
    }

    public final class RanksBridge {
        public void openRanks(org.bukkit.entity.Player player) {
            TridentRanks.this.openRanks(player);
        }

        public void openLeaderboards(org.bukkit.entity.Player player) {
            if (player == null || leaderboardsGui == null) {
                return;
            }
            leaderboardsGui.open(player, 1);
        }

        public boolean isAtLeast(java.util.UUID playerId, String requiredRankId) {
            if (rankService == null) {
                return false;
            }
            return rankService.isAtLeast(playerId, requiredRankId);
        }
    }

    /**
     * Stable entry-point used by external plugins.
     */
    public void openRanks(org.bukkit.entity.Player player) {
        if (player == null || playerRanksGui == null) {
            return;
        }
        playerRanksGui.open(player);
    }


    private static final class TridentRanksCommandModule implements TridentCommandModule {

        private final TridentRanksCommand command;

        private TridentRanksCommandModule(TridentRanks plugin, RankService rankService) {
            this.command = new TridentRanksCommand(plugin, rankService);
        }

        @Override
        public String name() {
            return "ranks";
        }

        @Override
        public boolean execute(org.bukkit.command.CommandSender sender, String[] args) {
            return command.onCommand(sender, null, "trident", args);
        }

        @Override
        public java.util.List<String> tabComplete(org.bukkit.command.CommandSender sender, String[] args) {
            return command.onTabComplete(sender, null, "trident", args);
        }

        @Override
        public java.util.List<String> helpLines() {
            return java.util.List.of(
                    "/trident ranks set <player> <rank>",
                    "/trident ranks remove <player> <rank>",
                    "/trident ranks addplaytime <player> <minutes>",
                    "/trident ranks resetdecay <player>",
                    "/trident ranks reload",
                    "/trident ranks info <player>"
            );
        }

        @Override
        public String permission() {
            return "trident.ranks.admin";
        }
    }

    public void reloadAll() {
        reloadConfig();
        SafeConfigLoader.ensureAndMerge(this, "config.yml");
        SafeConfigLoader.ensureAndMerge(this, "ranks.yml");
        SafeConfigLoader.ensureAndMerge(this, "titles.yml");
        SafeConfigLoader.ensureAndMerge(this, "leaderboards.yml");
        reloadConfig();
        configs.reload();
        rankService.reload();
    }

    private TridentCoreApi loadCoreApi() {
        RegisteredServiceProvider<TridentCoreApi> provider =
                Bukkit.getServicesManager().getRegistration(TridentCoreApi.class);
        return provider != null ? provider.getProvider() : null;
    }

    private void registerPlaceholders() {
        if (!configs.general().hooksUsePlaceholderApi()) {
            return;
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            getLogger().warning("PlaceholderAPI not enabled; TridentRanks placeholders will not be registered.");
            return;
        }
        new TridentRanksExpansion(this).register();
    }

    public RankService rankService() {
        return rankService;
    }

    private void logStartupBuildInfo() {
        URL jarLocation = getClass().getProtectionDomain().getCodeSource() != null
                ? getClass().getProtectionDomain().getCodeSource().getLocation()
                : null;
        String pluginVersion = getDescription().getVersion();
        String implementationVersion = getClass().getPackage() != null
                ? getClass().getPackage().getImplementationVersion()
                : null;

        getLogger().info("[TridentRanks] Loaded from: " + (jarLocation != null ? jarLocation : "unknown"));
        getLogger().info("[TridentRanks] Version: " + pluginVersion
                + (implementationVersion != null ? " (impl=" + implementationVersion + ")" : ""));
    }
}
