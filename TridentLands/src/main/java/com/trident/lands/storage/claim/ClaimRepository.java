package com.trident.lands.storage.claim;

import com.trident.lands.claim.Claim;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ClaimRepository {

    CompletableFuture<Void> initialize();

    CompletableFuture<List<Claim>> loadAllClaims();

    CompletableFuture<Void> insert(Claim claim);

    CompletableFuture<Boolean> deleteByChunk(String world, int x, int z);

    CompletableFuture<List<Claim>> findByOwner(UUID owner);

    CompletableFuture<Void> updateMeta(Claim claim);

    CompletableFuture<Void> updateStatus(Claim claim);

    /**
     * Replaces all trust rows for this claim (memory is already updated on {@link Claim}).
     */
    CompletableFuture<Void> replaceTrusts(Claim claim);
}
