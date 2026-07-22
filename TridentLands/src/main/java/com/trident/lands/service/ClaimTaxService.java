package com.trident.lands.service;

import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimStatus;
import com.trident.lands.config.LandsConfig;
import com.trident.lands.storage.claim.ClaimRepository;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public final class ClaimTaxService {

    private final JavaPlugin plugin;
    private final ClaimManager claimManager;
    private final ClaimRepository claimRepository;
    private final EconomyService economyService;
    private volatile LandsConfig config;
    private BukkitTask task;
    private volatile long lastRunEpochMillis;

    public ClaimTaxService(
            JavaPlugin plugin,
            ClaimManager claimManager,
            ClaimRepository claimRepository,
            EconomyService economyService,
            LandsConfig config
    ) {
        this.plugin = plugin;
        this.claimManager = claimManager;
        this.claimRepository = claimRepository;
        this.economyService = economyService;
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public void start() {
        stop();
        if (!config.tax().enabled()) {
            return;
        }
        long periodTicks = Math.max(20L * 60L, config.tax().intervalHours() * 20L * 60L * 60L);
        task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::runTaxCycle, periodTicks, periodTicks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void runTaxCycle() {
        lastRunEpochMillis = System.currentTimeMillis();
        List<Claim> claims = claimManager.allClaims();
        long now = System.currentTimeMillis();
        for (Claim claim : claims) {
            if (claim.status() == ClaimStatus.ABANDONED) {
                continue;
            }
            double cost = config.tax().costPerChunk();
            boolean paid = economyService.charge(claim.ownerUUID(), cost);
            if (paid) {
                if (claim.status() != ClaimStatus.ACTIVE || claim.unpaidSinceEpochMillis() != 0L) {
                    claim.setStatus(ClaimStatus.ACTIVE);
                    claim.setUnpaidSinceEpochMillis(0L);
                    claimRepository.updateStatus(claim);
                }
            } else {
                if (claim.unpaidSinceEpochMillis() == 0L) {
                    claim.setUnpaidSinceEpochMillis(now);
                    claim.setStatus(ClaimStatus.UNPAID);
                    claimRepository.updateStatus(claim);
                } else if (Duration.between(
                        Instant.ofEpochMilli(claim.unpaidSinceEpochMillis()),
                        Instant.ofEpochMilli(now)
                ).toHours() >= config.tax().unpaidGraceHours()) {
                    claim.setStatus(ClaimStatus.ABANDONED);
                    claimRepository.updateStatus(claim);
                }
            }
            markInactiveAbandoned(claim, now);
        }
    }

    private void markInactiveAbandoned(Claim claim, long now) {
        if (!config.abandon().enabled() || claim.status() == ClaimStatus.ABANDONED) {
            return;
        }
        OfflinePlayer owner = Bukkit.getOfflinePlayer(claim.ownerUUID());
        long lastPlayed = owner.getLastPlayed();
        if (lastPlayed <= 0L) {
            return;
        }
        long inactiveMs = now - lastPlayed;
        long days = Duration.ofMillis(Math.max(0L, inactiveMs)).toDays();
        if (days >= config.abandon().inactivityDays()) {
            claim.setStatus(ClaimStatus.ABANDONED);
            claimRepository.updateStatus(claim);
        }
    }

    public long lastRunEpochMillis() {
        return lastRunEpochMillis;
    }
}
