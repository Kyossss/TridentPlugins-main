package com.trident.lands.service;

import com.trident.lands.config.LandsConfig;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class LandEventService {

    private final Map<String, Boolean> enabled = new ConcurrentHashMap<>();
    private volatile LandsConfig config;

    public LandEventService(LandsConfig config) {
        this.config = config;
        config.events().multipliers().keySet().forEach(key -> enabled.put(key, false));
    }

    public void updateConfig(LandsConfig config) {
        this.config = config;
        config.events().multipliers().keySet().forEach(key -> enabled.putIfAbsent(key, false));
    }

    public void setEnabled(String key, boolean value) {
        enabled.put(key, value);
    }

    public boolean isEnabled(String key) {
        return enabled.getOrDefault(key, false);
    }

    public double multiplier(String key) {
        if (!isEnabled(key)) {
            return 1.0;
        }
        return config.events().multipliers().getOrDefault(key, 1.0);
    }
}
