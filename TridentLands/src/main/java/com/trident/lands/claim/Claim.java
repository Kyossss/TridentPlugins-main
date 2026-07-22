package com.trident.lands.claim;

import com.trident.lands.util.ChunkKey;
import org.bukkit.Chunk;
import org.bukkit.Location;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Claim {

    private final UUID claimId;
    private final UUID ownerUUID;
    private final String world;
    private final int chunkX;
    private final int chunkZ;
    private final Instant creationTime;
    private final ClaimType claimType;
    private final Map<UUID, TrustRole> trusts = new ConcurrentHashMap<>();
    private final Map<ClaimFlag, Boolean> flags = new ConcurrentHashMap<>();
    private volatile String name;
    private volatile String icon;
    private volatile int upgradeTier;
    private volatile ClaimStatus status;
    private volatile long unpaidSinceEpochMillis;

    public Claim(
            UUID claimId,
            UUID ownerUUID,
            String world,
            int chunkX,
            int chunkZ,
            Instant creationTime,
            ClaimType claimType
    ) {
        this(claimId, ownerUUID, world, chunkX, chunkZ, creationTime, claimType, "Claim", "GRASS_BLOCK", 1, ClaimStatus.ACTIVE, 0L);
    }

    public Claim(
            UUID claimId,
            UUID ownerUUID,
            String world,
            int chunkX,
            int chunkZ,
            Instant creationTime,
            ClaimType claimType,
            String name,
            String icon,
            int upgradeTier,
            ClaimStatus status,
            long unpaidSinceEpochMillis
    ) {
        this.claimId = claimId;
        this.ownerUUID = ownerUUID;
        this.world = world;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.creationTime = creationTime;
        this.claimType = claimType;
        this.name = name;
        this.icon = icon;
        this.upgradeTier = upgradeTier;
        this.status = status;
        this.unpaidSinceEpochMillis = unpaidSinceEpochMillis;
    }

    public static Claim fromChunk(UUID claimId, UUID owner, Chunk chunk, ClaimType type) {
        return new Claim(
                claimId,
                owner,
                chunk.getWorld().getName(),
                chunk.getX(),
                chunk.getZ(),
                Instant.now(),
                type
        );
    }

    public boolean contains(Location location) {
        return boundary().contains(location);
    }

    public ChunkKey key() {
        return new ChunkKey(world, chunkX, chunkZ);
    }

    public UUID claimId() {
        return claimId;
    }

    public UUID ownerUUID() {
        return ownerUUID;
    }

    public String world() {
        return world;
    }

    public int chunkX() {
        return chunkX;
    }

    public int chunkZ() {
        return chunkZ;
    }

    public Instant creationTime() {
        return creationTime;
    }

    public ClaimType claimType() {
        return claimType;
    }

    public Map<UUID, TrustRole> trusts() {
        return trusts;
    }

    public ClaimBoundary boundary() {
        return new ChunkBoundary(world, chunkX, chunkZ);
    }

    public Map<ClaimFlag, Boolean> flags() {
        return flags;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String icon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public int upgradeTier() {
        return upgradeTier;
    }

    public void setUpgradeTier(int upgradeTier) {
        this.upgradeTier = upgradeTier;
    }

    public ClaimStatus status() {
        return status;
    }

    public void setStatus(ClaimStatus status) {
        this.status = status;
    }

    public long unpaidSinceEpochMillis() {
        return unpaidSinceEpochMillis;
    }

    public void setUnpaidSinceEpochMillis(long unpaidSinceEpochMillis) {
        this.unpaidSinceEpochMillis = unpaidSinceEpochMillis;
    }
}
