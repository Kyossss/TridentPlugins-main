package com.trident.lands.service;

import com.trident.lands.claim.Claim;
import com.trident.lands.config.LandsConfig;
import com.trident.lands.storage.market.MarketListing;
import com.trident.lands.storage.market.MarketplaceRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class MarketplaceService {

    private final MarketplaceRepository repository;
    private final EconomyService economyService;
    private volatile LandsConfig config;

    public MarketplaceService(MarketplaceRepository repository, EconomyService economyService, LandsConfig config) {
        this.repository = repository;
        this.economyService = economyService;
        this.config = config;
    }

    public CompletableFuture<Void> initialize() {
        return repository.initialize();
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    public CompletableFuture<Void> list(Claim claim, double price) {
        return repository.upsert(new MarketListing(claim.claimId(), claim.ownerUUID(), price, Instant.now()));
    }

    public CompletableFuture<Optional<MarketListing>> find(Claim claim) {
        return repository.findByClaim(claim.claimId());
    }

    public CompletableFuture<Void> cancel(Claim claim) {
        return repository.deleteByClaim(claim.claimId());
    }

    public CompletableFuture<Boolean> buy(Claim claim, java.util.UUID buyerUuid) {
        if (!config.marketplace().enabled()) {
            return CompletableFuture.completedFuture(false);
        }
        return find(claim).thenCompose(optional -> {
            if (optional.isEmpty()) {
                return CompletableFuture.completedFuture(false);
            }
            MarketListing listing = optional.get();
            if (!economyService.charge(buyerUuid, listing.price())) {
                return CompletableFuture.completedFuture(false);
            }
            economyService.deposit(listing.ownerUuid(), listing.price());
            return cancel(claim).thenApply(ignored -> true);
        });
    }
}
