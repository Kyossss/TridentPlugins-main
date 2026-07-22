package com.trident.lands.metrics;

import com.trident.lands.service.BorderVisualizationService;
import com.trident.lands.service.ClaimManager;
import com.trident.lands.service.ClaimTaxService;
import com.trident.lands.storage.Database;
import com.trident.lands.storage.market.MarketplaceRepository;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

public final class DiagnosticsService {

    private final ClaimManager claimManager;
    private final Database database;
    private final BorderVisualizationService borderService;
    private final ClaimTaxService taxService;
    private final MarketplaceRepository marketplaceRepository;

    public DiagnosticsService(
            ClaimManager claimManager,
            Database database,
            BorderVisualizationService borderService,
            ClaimTaxService taxService,
            MarketplaceRepository marketplaceRepository
    ) {
        this.claimManager = claimManager;
        this.database = database;
        this.borderService = borderService;
        this.taxService = taxService;
        this.marketplaceRepository = marketplaceRepository;
    }

    public CompletableFuture<String> debugReport() {
        return marketplaceRepository.all().thenApply(listings ->
                "claims=" + claimManager.totalClaims()
                        + ", db=" + database.type()
                        + ", borderTasks=" + borderService.activeRenderTasks()
                        + ", marketplaceListings=" + listings.size()
                        + ", lastTaxRun=" + taxService.lastRunEpochMillis()
                        + ", avgLookupNanos=" + claimManager.averageLookupNanos()
        );
    }
}
