package com.trident.lands.config;

public record LandsConfig(
        DatabaseSettings database,
        ClaimSettings claims,
        TeleportSettings teleport,
        ProtectionSettings protection,
        VisualSettings visual,
        MessageSettings messages,
        FlagDefaults flags,
        EconomySettings economy,
        TaxSettings tax,
        AbandonSettings abandon,
        MarketplaceSettings marketplace,
        MapSettings map,
        WorldSettings worlds,
        UpgradeSettings upgrades,
        NameSettings names,
        IconSettings icons,
        AntiGriefSettings antiGrief,
        PowerSettings power,
        EventSettings events,
        BorderSettings border,
        LangSettings lang,
        BackupSettings backup,
        DebugSettings debug
) {
    public record DatabaseSettings(
            String type,
            String sqliteFile,
            MysqlSettings mysql
    ) {
    }

    public record MysqlSettings(
            String host,
            int port,
            String database,
            String username,
            String password,
            int poolSize
    ) {
    }

    public record ClaimSettings(
            double costPerChunk,
            double expansionCost,
            int maxChunksPerPlayer,
            int maxClaimsPerPlayer,
            int maxChunksPerWorld,
            boolean autoClaimEnabled,
            boolean saveOnGuiChange
    ) {
    }

    public record TeleportSettings(
            int delay,
            boolean combatBlock,
            boolean safeTeleport
    ) {
    }

    public record ProtectionSettings(
            boolean blockBreak,
            boolean blockPlace,
            boolean containerAccess,
            boolean doorUse,
            boolean redstoneUse
    ) {
    }

    public record VisualSettings(
            boolean borderParticles,
            int borderDuration
    ) {
    }

    public record MessageSettings(
            MessageFormat enter,
            MessageFormat leave
    ) {
    }

    public record MessageFormat(
            String text,
            String title,
            String subtitle,
            String actionbar
    ) {
    }

    public record FlagDefaults(
            boolean pvp,
            boolean mobSpawn,
            boolean fireSpread,
            boolean redstone,
            boolean chestAccess,
            boolean villagerTrading,
            boolean explosions,
            boolean itemPickup
    ) {
    }

    public record EconomySettings(
            boolean enabled,
            double claimCost,
            double expansionCost,
            double upgradeCost
    ) {
    }

    public record TaxSettings(
            boolean enabled,
            double costPerChunk,
            int intervalHours,
            int unpaidGraceHours
    ) {
    }

    public record AbandonSettings(
            boolean enabled,
            int inactivityDays
    ) {
    }

    public record MarketplaceSettings(
            boolean enabled,
            boolean allowAbandonedPurchase
    ) {
    }

    public record MapSettings(
            int size,
            WebMapSettings dynmap,
            WebMapSettings bluemap
    ) {
    }

    public record WebMapSettings(
            boolean enabled
    ) {
    }

    public record WorldSettings(
            java.util.Map<String, Boolean> enabledWorlds
    ) {
        public boolean isWorldEnabled(String worldName) {
            return enabledWorlds.getOrDefault(worldName, true);
        }
    }

    public record UpgradeSettings(
            java.util.Map<Integer, UpgradeTier> tiers
    ) {
    }

    public record UpgradeTier(
            int maxChunks,
            int maxMembers,
            boolean allowSpecialFlags,
            int protectionStrength,
            double cost
    ) {
    }

    public record NameSettings(
            int maxLength
    ) {
    }

    public record IconSettings(
            java.util.List<String> available
    ) {
    }

    public record AntiGriefSettings(
            boolean enabled,
            int blockBreakThreshold,
            int tntThreshold,
            int lavaThreshold,
            int containerThreshold,
            int windowSeconds
    ) {
    }

    public record PowerSettings(
            boolean enabled,
            int powerPerPlayer,
            int powerPerClaim
    ) {
    }

    public record EventSettings(
            java.util.Map<String, Double> multipliers
    ) {
    }

    public record BorderSettings(
            String mode,
            int durationSeconds,
            boolean showCorners,
            int height
    ) {
    }

    public record LangSettings(
            String defaultLang
    ) {
    }

    public record BackupSettings(
            String folder,
            int retention,
            boolean includeLogs,
            int autoHours
    ) {
    }

    public record DebugSettings(
            boolean enabled
    ) {
    }
}
