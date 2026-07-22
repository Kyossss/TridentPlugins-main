package com.trident.lands.migration;

import com.trident.lands.service.ClaimManager;

/**
 * Future importer hook (WorldGuard/GriefPrevention/Lands).
 */
public interface ImportAdapter {

    String id();

    boolean available();

    void importClaims(ClaimManager claimManager) throws Exception;
}
