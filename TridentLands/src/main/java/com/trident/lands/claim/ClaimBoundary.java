package com.trident.lands.claim;

import org.bukkit.Location;

import java.util.Set;

/**
 * Abstraction for future claim shapes (chunk, rectangular, polygon, circular).
 */
public interface ClaimBoundary {

    boolean contains(Location location);

    String world();

    Set<ChunkPoint> coveredChunks();
}
