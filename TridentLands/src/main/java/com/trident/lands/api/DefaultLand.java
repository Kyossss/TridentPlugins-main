package com.trident.lands.api;

import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimFlag;
import com.trident.lands.claim.ClaimStatus;
import com.trident.lands.claim.ClaimType;
import com.trident.lands.service.ClaimFlagService;
import com.trident.lands.service.ClaimManager;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.UUID;

public final class DefaultLand implements Land {

    private final Claim claim;
    private final ClaimManager claimManager;
    private final ClaimFlagService flagService;

    public DefaultLand(Claim claim, ClaimManager claimManager, ClaimFlagService flagService) {
        this.claim = claim;
        this.claimManager = claimManager;
        this.flagService = flagService;
    }

    @Override
    public UUID id() {
        return claim.claimId();
    }

    @Override
    public UUID owner() {
        return claim.ownerUUID();
    }

    @Override
    public String world() {
        return claim.world();
    }

    @Override
    public int chunkX() {
        return claim.chunkX();
    }

    @Override
    public int chunkZ() {
        return claim.chunkZ();
    }

    @Override
    public String name() {
        return claim.name();
    }

    @Override
    public String icon() {
        return claim.icon();
    }

    @Override
    public ClaimType type() {
        return claim.claimType();
    }

    @Override
    public ClaimStatus status() {
        return claim.status();
    }

    @Override
    public boolean hasFlag(ClaimFlag flag) {
        return flagService.getFlag(claim, flag);
    }

    @Override
    public boolean contains(Location location) {
        return claim.contains(location);
    }

    @Override
    public boolean canBuild(Player player) {
        return claimManager.canBuild(player.getUniqueId(), claim);
    }
}
