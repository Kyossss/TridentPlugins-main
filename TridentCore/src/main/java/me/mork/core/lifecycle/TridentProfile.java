package me.mork.core.lifecycle;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TridentProfile {

    private final UUID uuid;
    private final String name;

    private final Map<String, Object> pluginData = new HashMap<>();

    /* ========================= */
    /* === PLAYTIME === */
    /* ========================= */

    private long playtimeMinutes;

    public TridentProfile(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        this.playtimeMinutes = 0L;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public Map<String, Object> pluginData() {
        return Collections.unmodifiableMap(pluginData);
    }

    public Object getPluginData(String key) {
        return pluginData.get(key);
    }

    public void setPluginData(String key, Object value) {
        if (value == null) {
            pluginData.remove(key);
        } else {
            pluginData.put(key, value);
        }
    }

    public Object removePluginData(String key) {
        return pluginData.remove(key);
    }

    /* ========================= */
    /* === PLAYTIME API === */
    /* ========================= */

    public long getPlaytimeMinutes() {
        return playtimeMinutes;
    }

    public void setPlaytimeMinutes(long minutes) {
        this.playtimeMinutes = Math.max(0, minutes);
    }

    public void addPlaytimeMinutes(long minutes) {
        if (minutes > 0) {
            this.playtimeMinutes += minutes;
        }
    }
}
