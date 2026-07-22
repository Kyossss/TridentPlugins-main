package com.trident.lands.api;

import com.trident.lands.claim.ClaimFlag;
import com.trident.lands.claim.ClaimStatus;
import com.trident.lands.claim.ClaimType;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Read-only API contract exposed to external plugins.
 */
public interface Land {

    UUID id();

    UUID owner();

    String world();

    int chunkX();

    int chunkZ();

    String name();

    String icon();

    ClaimType type();

    ClaimStatus status();

    boolean hasFlag(ClaimFlag flag);

    boolean contains(Location location);

    boolean canBuild(Player player);
}
