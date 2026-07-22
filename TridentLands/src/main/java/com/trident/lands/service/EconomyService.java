package com.trident.lands.service;

import com.trident.lands.config.LandsConfig;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class EconomyService {

    private final JavaPlugin plugin;
    private volatile LandsConfig config;
    private volatile Economy economy;

    public EconomyService(JavaPlugin plugin, LandsConfig config) {
        this.plugin = plugin;
        this.config = config;
        hookVault();
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public void hookVault() {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("Vault")) {
            economy = null;
            return;
        }
        RegisteredServiceProvider<Economy> provider = Bukkit.getServicesManager().getRegistration(Economy.class);
        economy = provider == null ? null : provider.getProvider();
    }

    public boolean isAvailable() {
        return economy != null;
    }

    public boolean charge(Player player, double amount) {
        return charge(player.getUniqueId(), amount);
    }

    public boolean charge(java.util.UUID playerUuid, double amount) {
        if (amount <= 0 || !config.economy().enabled()) {
            return true;
        }
        if (economy == null) {
            return false;
        }
        OfflinePlayer player = Bukkit.getOfflinePlayer(playerUuid);
        if (!economy.has(player, amount)) {
            return false;
        }
        return economy.withdrawPlayer(player, amount).transactionSuccess();
    }

    public void deposit(java.util.UUID playerUuid, double amount) {
        if (amount <= 0 || !config.economy().enabled() || economy == null) {
            return;
        }
        economy.depositPlayer(Bukkit.getOfflinePlayer(playerUuid), amount);
    }
}
