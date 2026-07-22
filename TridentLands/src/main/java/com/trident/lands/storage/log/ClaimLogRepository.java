package com.trident.lands.storage.log;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ClaimLogRepository {

    CompletableFuture<Void> initialize();

    CompletableFuture<Void> insert(ClaimLogEntry entry);

    CompletableFuture<List<ClaimLogEntry>> latest(UUID claimId, int limit);
}
