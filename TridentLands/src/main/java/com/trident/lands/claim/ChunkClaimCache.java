package com.trident.lands.claim;

import com.trident.lands.util.ChunkKey;
import org.bukkit.Location;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class ChunkClaimCache {

    private final Map<ChunkKey, Claim> claimsByChunk = new ConcurrentHashMap<>();

    public Optional<Claim> get(Location location) {
        if (location.getWorld() == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(claimsByChunk.get(ChunkKey.from(location)));
    }

    public Optional<Claim> get(ChunkKey key) {
        return Optional.ofNullable(claimsByChunk.get(key));
    }

    public void put(Claim claim) {
        claimsByChunk.put(claim.key(), claim);
    }

    public Claim remove(ChunkKey key) {
        return claimsByChunk.remove(key);
    }

    public int size() {
        return claimsByChunk.size();
    }

    public void clear() {
        claimsByChunk.clear();
    }
}
