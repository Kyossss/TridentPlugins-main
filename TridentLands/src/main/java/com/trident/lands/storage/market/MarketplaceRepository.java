package com.trident.lands.storage.market;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface MarketplaceRepository {

    CompletableFuture<Void> initialize();

    CompletableFuture<Void> upsert(MarketListing listing);

    CompletableFuture<Optional<MarketListing>> findByClaim(UUID claimId);

    CompletableFuture<Void> deleteByClaim(UUID claimId);

    CompletableFuture<List<MarketListing>> all();
}
