package com.trident.lands.service;

import com.trident.lands.alliance.ClaimAllianceInvite;
import com.trident.lands.api.AllianceService;
import com.trident.lands.claim.Claim;
import com.trident.lands.storage.alliance.AllianceRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class LandAllianceService implements AllianceService {

    private final AllianceRepository repository;
    private final Map<UUID, List<UUID>> allianceCache = new ConcurrentHashMap<>();
    private final Map<UUID, ClaimAllianceInvite> pendingInvites = new ConcurrentHashMap<>();

    public LandAllianceService(AllianceRepository repository) {
        this.repository = repository;
    }

    public CompletableFuture<Void> initialize(List<Claim> claims) {
        return repository.initialize().thenCompose(ignored -> {
            List<CompletableFuture<Void>> futures = new ArrayList<>();
            for (Claim claim : claims) {
                futures.add(repository.alliedClaims(claim.claimId()).thenAccept(allies ->
                        allianceCache.put(claim.claimId(), new java.util.concurrent.CopyOnWriteArrayList<>(allies))
                ));
            }
            return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
        });
    }

    @Override
    public CompletableFuture<Void> createAlliance(Claim first, Claim second) {
        if (first.claimId().equals(second.claimId())) {
            return CompletableFuture.completedFuture(null);
        }
        allianceCache.computeIfAbsent(first.claimId(), ignored -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(second.claimId());
        allianceCache.computeIfAbsent(second.claimId(), ignored -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(first.claimId());
        return repository.create(first.claimId(), second.claimId());
    }

    @Override
    public CompletableFuture<Void> removeAlliance(Claim first, Claim second) {
        List<UUID> firstAllies = allianceCache.get(first.claimId());
        if (firstAllies != null) {
            firstAllies.remove(second.claimId());
        }
        List<UUID> secondAllies = allianceCache.get(second.claimId());
        if (secondAllies != null) {
            secondAllies.remove(first.claimId());
        }
        return repository.remove(first.claimId(), second.claimId());
    }

    @Override
    public boolean areAllied(Claim first, Claim second) {
        List<UUID> allies = allianceCache.getOrDefault(first.claimId(), List.of());
        return allies.contains(second.claimId());
    }

    @Override
    public List<UUID> alliedClaimIds(Claim claim) {
        return new ArrayList<>(allianceCache.getOrDefault(claim.claimId(), List.of()));
    }

    public void invite(Claim fromClaim, Claim toClaim, UUID inviter, UUID invitee) {
        pendingInvites.put(invitee, new ClaimAllianceInvite(fromClaim.claimId(), toClaim.claimId(), inviter, invitee));
    }

    public Optional<ClaimAllianceInvite> pendingInvite(UUID invitee) {
        return Optional.ofNullable(pendingInvites.get(invitee));
    }

    public void clearInvite(UUID invitee) {
        pendingInvites.remove(invitee);
    }
}
