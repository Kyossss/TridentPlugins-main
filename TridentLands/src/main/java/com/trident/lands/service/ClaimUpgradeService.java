package com.trident.lands.service;

import com.trident.lands.claim.Claim;
import com.trident.lands.config.LandsConfig;
import com.trident.lands.storage.claim.ClaimRepository;

import java.util.concurrent.CompletableFuture;

public final class ClaimUpgradeService {

    private final EconomyService economyService;
    private final ClaimRepository claimRepository;
    private volatile LandsConfig config;

    public ClaimUpgradeService(EconomyService economyService, ClaimRepository claimRepository, LandsConfig config) {
        this.economyService = economyService;
        this.claimRepository = claimRepository;
        this.config = config;
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public CompletableFuture<Boolean> upgrade(Claim claim) {
        int nextTier = claim.upgradeTier() + 1;
        LandsConfig.UpgradeTier tier = config.upgrades().tiers().get(nextTier);
        if (tier == null) {
            return CompletableFuture.completedFuture(false);
        }
        double price = tier.cost() <= 0 ? config.economy().upgradeCost() : tier.cost();
        if (!economyService.charge(claim.ownerUUID(), price)) {
            return CompletableFuture.completedFuture(false);
        }
        claim.setUpgradeTier(nextTier);
        return claimRepository.updateMeta(claim).thenApply(ignored -> true);
    }

    public int maxChunksFor(Claim claim) {
        LandsConfig.UpgradeTier tier = config.upgrades().tiers().get(claim.upgradeTier());
        if (tier == null) {
            return config.claims().maxChunksPerPlayer();
        }
        return tier.maxChunks();
    }
}
