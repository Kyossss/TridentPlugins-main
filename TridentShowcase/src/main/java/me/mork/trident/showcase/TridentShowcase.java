package me.mork.trident.showcase;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.mork.trident.showcase.command.ShowcaseCommand;
import me.mork.trident.showcase.config.ShowcaseConfig;
import me.mork.trident.showcase.listener.ShowcaseBlockListener;
import me.mork.trident.showcase.listener.ShowcaseChatListener;
import me.mork.trident.showcase.listener.ShowcaseEntityListener;
import me.mork.trident.showcase.listener.ShowcaseGuiListener;
import me.mork.trident.showcase.listener.ShowcaseNexoListener;
import me.mork.trident.showcase.listener.ShowcaseQuitListener;
import org.bukkit.Bukkit;
import me.mork.trident.showcase.service.ShowcaseManager;
import me.mork.trident.showcase.service.ShowcasePurchaseService;
import me.mork.trident.showcase.storage.ShowcaseStorage;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class TridentShowcase extends JavaPlugin {

    private ShowcaseConfig showcaseConfig;
    private ShowcaseStorage storage;
    private ShowcaseManager manager;
    private ShowcasePurchaseService purchaseService;
    private final Map<UUID, String> pendingPlacement = new ConcurrentHashMap<>();
    private final Map<UUID, String> pendingRename = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.showcaseConfig = new ShowcaseConfig(this);
        this.showcaseConfig.reload();
        this.storage = new ShowcaseStorage(this);
        this.storage.load();
        this.manager = new ShowcaseManager(this, storage, showcaseConfig);
        this.purchaseService = new ShowcasePurchaseService(this);
        this.manager.startup();

        getServer().getPluginManager().registerEvents(new ShowcaseGuiListener(this), this);
        getServer().getPluginManager().registerEvents(new ShowcaseEntityListener(this), this);
        getServer().getPluginManager().registerEvents(new ShowcaseBlockListener(this), this);
        getServer().getPluginManager().registerEvents(new ShowcaseChatListener(this), this);
        getServer().getPluginManager().registerEvents(new ShowcaseQuitListener(this), this);
        if (Bukkit.getPluginManager().getPlugin("Nexo") != null) {
            getServer().getPluginManager().registerEvents(new ShowcaseNexoListener(this), this);
        }

        PluginCommand cmd = getCommand("ts");
        if (cmd != null) {
            ShowcaseCommand executor = new ShowcaseCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        } else {
            getLogger().severe("Command 'ts' missing from plugin.yml");
        }

        getLogger().info("TridentShowcase enabled");
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            manager.shutdown();
        }
        getLogger().info("TridentShowcase disabled");
    }

    public void reloadAll() {
        reloadConfig();
        showcaseConfig.reload();
        manager.reloadFromDisk();
    }

    public ShowcaseConfig showcaseConfig() {
        return showcaseConfig;
    }

    public ShowcaseStorage storage() {
        return storage;
    }

    public ShowcaseManager manager() {
        return manager;
    }

    public ShowcasePurchaseService purchaseService() {
        return purchaseService;
    }

    public void setPendingPlacement(UUID playerId, String catalogKey) {
        pendingPlacement.put(playerId, catalogKey);
    }

    public String takePendingPlacement(UUID playerId) {
        return pendingPlacement.remove(playerId);
    }

    public void setPendingRename(UUID playerId, String catalogKey) {
        pendingRename.put(playerId, catalogKey);
    }

    public String pendingRename(UUID playerId) {
        return pendingRename.get(playerId);
    }

    public void clearPendingRename(UUID playerId) {
        pendingRename.remove(playerId);
    }

    public String takePendingRename(UUID playerId) {
        return pendingRename.remove(playerId);
    }

    public void clearPendingFor(UUID playerId) {
        pendingPlacement.remove(playerId);
        pendingRename.remove(playerId);
    }
}
