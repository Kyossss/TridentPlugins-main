package com.trident.lands.service;

import com.trident.lands.api.FlagService;
import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimFlag;
import com.trident.lands.config.LandsConfig;
import com.trident.lands.storage.flag.ClaimFlagRepository;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class ClaimFlagService implements FlagService {

    private final ClaimFlagRepository repository;
    private volatile LandsConfig config;

    public ClaimFlagService(ClaimFlagRepository repository, LandsConfig config) {
        this.repository = repository;
        this.config = config;
    }

    public CompletableFuture<Void> initialize() {
        return repository.initialize();
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
    }

    @Override
    public CompletableFuture<Void> setFlag(Claim claim, ClaimFlag flag, boolean value) {
        claim.flags().put(flag, value);
        return repository.setFlag(claim.claimId(), flag, value);
    }

    @Override
    public boolean getFlag(Claim claim, ClaimFlag flag) {
        Boolean value = claim.flags().get(flag);
        if (value != null) {
            return value;
        }
        return defaultValue(flag);
    }

    @Override
    public void applyDefaults(Claim claim) {
        for (ClaimFlag flag : ClaimFlag.values()) {
            claim.flags().putIfAbsent(flag, defaultValue(flag));
        }
    }

    @Override
    public CompletableFuture<Void> loadFlags(Claim claim) {
        return repository.loadFlags(claim.claimId()).thenAccept(map -> {
            applyDefaults(claim);
            claim.flags().putAll(map);
        });
    }

    @Override
    public Map<ClaimFlag, Boolean> getFlags(Claim claim) {
        Map<ClaimFlag, Boolean> map = new EnumMap<>(ClaimFlag.class);
        for (ClaimFlag flag : ClaimFlag.values()) {
            map.put(flag, getFlag(claim, flag));
        }
        return map;
    }

    private boolean defaultValue(ClaimFlag flag) {
        LandsConfig.FlagDefaults defaults = config.flags();
        return switch (flag) {
            case ALLOW_PVP -> defaults.pvp();
            case ALLOW_MOB_SPAWN -> defaults.mobSpawn();
            case ALLOW_FIRE_SPREAD -> defaults.fireSpread();
            case ALLOW_REDSTONE -> defaults.redstone();
            case ALLOW_CHEST_ACCESS -> defaults.chestAccess();
            case ALLOW_VILLAGER_TRADING -> defaults.villagerTrading();
            case ALLOW_EXPLOSIONS -> defaults.explosions();
            case ALLOW_ITEM_PICKUP -> defaults.itemPickup();
        };
    }
}
