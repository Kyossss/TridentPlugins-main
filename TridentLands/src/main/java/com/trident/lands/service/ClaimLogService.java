package com.trident.lands.service;

import com.trident.lands.claim.Claim;
import com.trident.lands.storage.log.ClaimLogEntry;
import com.trident.lands.storage.log.ClaimLogRepository;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class ClaimLogService {

    private final ClaimLogRepository repository;

    public ClaimLogService(ClaimLogRepository repository) {
        this.repository = repository;
    }

    public CompletableFuture<Void> initialize() {
        return repository.initialize();
    }

    public void log(Claim claim, Player actor, String action, Location location) {
        if (location.getWorld() == null) {
            return;
        }
        repository.insert(new ClaimLogEntry(
                claim.claimId(),
                actor.getUniqueId(),
                action,
                location.getWorld().getName(),
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ(),
                Instant.now()
        ));
    }

    public CompletableFuture<List<ClaimLogEntry>> latest(Claim claim, int limit) {
        return repository.latest(claim.claimId(), limit);
    }
}
