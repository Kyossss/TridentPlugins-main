package com.trident.lands.storage.alliance;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface AllianceRepository {

    CompletableFuture<Void> initialize();

    CompletableFuture<Void> create(UUID firstClaim, UUID secondClaim);

    CompletableFuture<Void> remove(UUID firstClaim, UUID secondClaim);

    CompletableFuture<List<UUID>> alliedClaims(UUID claimId);
}
