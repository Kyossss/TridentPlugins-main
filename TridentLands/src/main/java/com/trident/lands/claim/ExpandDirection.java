package com.trident.lands.claim;

import org.bukkit.Chunk;

public enum ExpandDirection {
    NORTH(0, -1),
    SOUTH(0, 1),
    EAST(1, 0),
    WEST(-1, 0);

    private final int dx;
    private final int dz;

    ExpandDirection(int dx, int dz) {
        this.dx = dx;
        this.dz = dz;
    }

    public int dx() {
        return dx;
    }

    public int dz() {
        return dz;
    }

    public static ExpandDirection from(String input) {
        return ExpandDirection.valueOf(input.toUpperCase());
    }

    public Chunk offset(Chunk chunk, int amount) {
        return chunk.getWorld().getChunkAt(
                chunk.getX() + (dx * amount),
                chunk.getZ() + (dz * amount)
        );
    }
}
