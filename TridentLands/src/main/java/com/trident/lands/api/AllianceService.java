package com.trident.lands.api;

import com.trident.lands.claim.Claim;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface AllianceService {

    CompletableFuture<Void> createAlliance(Claim first, Claim second);

    CompletableFuture<Void> removeAlliance(Claim first, Claim second);

    boolean areAllied(Claim first, Claim second);

    List<java.util.UUID> alliedClaimIds(Claim claim);
}
