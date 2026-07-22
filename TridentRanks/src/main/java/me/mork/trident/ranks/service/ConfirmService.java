package me.mork.trident.ranks.service;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ConfirmService {
    private final JavaPlugin plugin;
    private final Map<String, Long> pending = new HashMap<>();

    public ConfirmService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean confirm(UUID uuid, String action, int seconds) {
        String key = uuid + ":" + action;
        long now = System.currentTimeMillis();
        Long expiry = pending.get(key);
        if (expiry == null || expiry < now) {
            pending.put(key, now + (seconds * 1000L));
            return false;
        }
        pending.remove(key);
        return true;
    }

    public boolean isArmed(UUID uuid, String action) {
        Long expiry = pending.get(uuid + ":" + action);
        return expiry != null && expiry >= System.currentTimeMillis();
    }

    public void clear(UUID uuid, String action) {
        pending.remove(uuid + ":" + action);
    }
}
