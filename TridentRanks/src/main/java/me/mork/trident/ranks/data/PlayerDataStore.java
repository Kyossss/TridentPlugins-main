package me.mork.trident.ranks.data;

import me.mork.trident.ranks.model.PlayerRankData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerDataStore {
    private final JavaPlugin plugin;
    private final File file;
    private final Map<UUID, PlayerRankData> cache = new ConcurrentHashMap<>();

    public PlayerDataStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "playerdata.yml");
        loadAll();
    }

    public PlayerRankData get(UUID uuid, String name) {
        return cache.computeIfAbsent(uuid, u -> {
            PlayerRankData data = new PlayerRankData();
            data.uuid = u;
            data.name = name;
            data.lastActiveMillis = System.currentTimeMillis();
            data.lastDecayResetMillis = System.currentTimeMillis();
            return data;
        });
    }

    public Collection<PlayerRankData> all() {
        return cache.values();
    }

    public void saveAsync() {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, this::flushSync);
    }

    public void saveNow() {
        flushSync();
    }

    public synchronized void flushSync() {
        YamlConfiguration yml = new YamlConfiguration();
        for (PlayerRankData d : cache.values()) {
            String p = "players." + d.uuid;
            yml.set(p + ".name", d.name);
            yml.set(p + ".rankId", d.rankId);
            yml.set(p + ".eligiblePlaytimeSeconds", d.eligiblePlaytimeSeconds);
            yml.set(p + ".lastActiveMillis", d.lastActiveMillis);
            yml.set(p + ".sessionEligibleSeconds", d.sessionEligibleSeconds);
            yml.set(p + ".lastDecayResetMillis", d.lastDecayResetMillis);
            yml.set(p + ".decayStartMillis", d.decayStartMillis);
            yml.set(p + ".activeSinceJoinSeconds", d.activeSinceJoinSeconds);
            yml.set(p + ".equippedTitleId", d.equippedTitleId);
            yml.set(p + ".equippedTagCategory", d.equippedTagCategory);
            yml.set(p + ".equippedTagPosition", d.equippedTagPosition);
            debugLog("Saving", d);
        }
        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save playerdata.yml: " + e.getMessage());
        }
    }

    private void loadAll() {
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        if (!yml.isConfigurationSection("players")) return;
        for (String key : Objects.requireNonNull(yml.getConfigurationSection("players")).getKeys(false)) {
            UUID uuid = UUID.fromString(key);
            String p = "players." + key;
            PlayerRankData d = new PlayerRankData();
            d.uuid = uuid;
            d.name = yml.getString(p + ".name", "Unknown");
            d.rankId = yml.getString(p + ".rankId");
            d.eligiblePlaytimeSeconds = yml.getLong(p + ".eligiblePlaytimeSeconds", 0);
            d.lastActiveMillis = yml.getLong(p + ".lastActiveMillis", System.currentTimeMillis());
            d.sessionEligibleSeconds = yml.getLong(p + ".sessionEligibleSeconds", 0);
            d.lastDecayResetMillis = yml.getLong(p + ".lastDecayResetMillis", yml.getLong(p + ".lastProtectedSessionEndMillis", d.lastActiveMillis));
            d.decayStartMillis = yml.getLong(p + ".decayStartMillis", 0);
            d.activeSinceJoinSeconds = yml.getLong(p + ".activeSinceJoinSeconds", 0);
            d.equippedTitleId = yml.getString(p + ".equippedTitleId");
            d.equippedTagCategory = yml.getString(p + ".equippedTagCategory");
            d.equippedTagPosition = yml.getInt(p + ".equippedTagPosition", 0);
            cache.put(uuid, d);
            debugLog("Loaded", d);
        }
    }

    private void debugLog(String action, PlayerRankData data) {
        if (!plugin.getConfig().getBoolean("debug", false)
                && !plugin.getConfig().getBoolean("tridentranks.debug", false)) {
            return;
        }
        plugin.getLogger().info("[PlayerDataStore] " + action
                + " uuid=" + data.uuid
                + " rankId=" + (data.rankId == null ? "none" : data.rankId)
                + " playtimeMinutes=" + (data.eligiblePlaytimeSeconds / 60L));
    }
}
