package com.trident.lands.api;

import com.trident.lands.claim.Claim;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ClaimService {

    CompletableFuture<Claim> createClaim(Player player, Chunk chunk);

    CompletableFuture<Boolean> removeClaim(Chunk chunk);

    Optional<Claim> getClaimAt(Location location);

    List<Claim> getClaimsOfPlayer(UUID ownerUuid);
}
