package com.trident.lands.api;

import org.bukkit.Location;

/**
 * Global access point for plugin integrations.
 */
public final class TridentLandsAPI {

    private static TridentLandsApiProvider provider;

    private TridentLandsAPI() {
    }

    public static void bind(TridentLandsApiProvider provider) {
        TridentLandsAPI.provider = provider;
    }

    public static Land getLandAt(Location location) {
        return provider == null ? null : provider.getLandAt(location);
    }

    public static ClaimService claimService() {
        return provider == null ? null : provider.claimService();
    }

    public static FlagService flagService() {
        return provider == null ? null : provider.flagService();
    }

    public static AllianceService allianceService() {
        return provider == null ? null : provider.allianceService();
    }

    public interface TridentLandsApiProvider {
        Land getLandAt(Location location);

        ClaimService claimService();

        FlagService flagService();

        AllianceService allianceService();
    }
}
