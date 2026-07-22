package com.trident.lands.util;

import org.bukkit.Chunk;
import org.bukkit.Location;

/**
 * Immutable cache key with precomputed hash for hot claim lookups.
 */
public final class ChunkKey {

    private final String world;
    private final int x;
    private final int z;
    private final int hash;

    public ChunkKey(String world, int x, int z) {
        this.world = world;
        this.x = x;
        this.z = z;
        int h = 31;
        h = h * 17 + world.hashCode();
        h = h * 17 + x;
        h = h * 17 + z;
        this.hash = h;
    }

    public static ChunkKey from(Chunk chunk) {
        return new ChunkKey(chunk.getWorld().getName(), chunk.getX(), chunk.getZ());
    }

    public static ChunkKey from(Location location) {
        return new ChunkKey(
                location.getWorld().getName(),
                location.getChunk().getX(),
                location.getChunk().getZ()
        );
    }

    public String world() {
        return world;
    }

    public int x() {
        return x;
    }

    public int z() {
        return z;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof ChunkKey other)) return false;
        return x == other.x && z == other.z && world.equals(other.world);
    }

    @Override
    public int hashCode() {
        return hash;
    }

    @Override
    public String toString() {
        return world + ":" + x + ":" + z;
    }
}
