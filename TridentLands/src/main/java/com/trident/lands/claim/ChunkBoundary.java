package com.trident.lands.claim;

import org.bukkit.Location;

import java.util.Set;

public record ChunkBoundary(String world, int chunkX, int chunkZ) implements ClaimBoundary {
    @Override
    public boolean contains(Location location) {
        if (location.getWorld() == null) {
            return false;
        }
        return world.equals(location.getWorld().getName())
                && chunkX == location.getChunk().getX()
                && chunkZ == location.getChunk().getZ();
    }

    @Override
    public Set<ChunkPoint> coveredChunks() {
        return Set.of(new ChunkPoint(chunkX, chunkZ));
    }
}
