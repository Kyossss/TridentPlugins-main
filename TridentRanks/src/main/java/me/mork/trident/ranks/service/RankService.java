package me.mork.trident.ranks.service;

import me.mork.trident.ranks.TridentRanks;
import me.mork.trident.ranks.gui.PlayerRanksGui;
import me.mork.trident.ranks.config.Configs;
import me.mork.trident.ranks.data.PlayerDataStore;
import me.mork.trident.ranks.leaderboard.AjLeaderboardAdapter;
import me.mork.trident.ranks.api.TridentRankApi;
import me.mork.trident.ranks.model.LeaderboardEntry;
import me.mork.trident.ranks.model.PlayerRankData;
import me.mork.trident.ranks.model.RankDefinition;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RankService implements Listener, TridentRankApi {
    private final TridentRanks plugin;
    private final Configs configs;
    private final PlayerDataStore dataStore;
    private final AjLeaderboardAdapter adapter;
    private final Map<UUID, Long> lastMovement = new ConcurrentHashMap<>();
    private final Map<UUID, Location> lastLocation = new ConcurrentHashMap<>();
    private final Map<String, Map<Integer, List<LeaderboardEntry>>> leaderboardCache = new ConcurrentHashMap<>();
    private PlayerRanksGui playerRanksGui;
    private int playTask;
    private int decayTask;
    private int leaderboardTask;

    public RankService(TridentRanks plugin, Configs configs, PlayerDataStore dataStore, AjLeaderboardAdapter adapter) {
        this.plugin = plugin;
        this.configs = configs;
        this.dataStore = dataStore;
        this.adapter = adapter;
    }

    public void start() {
        playTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::tickPlaytime, 20L, 20L);
        long decayInterval = Math.max(20L, configs.general().decayCheckIntervalSeconds() * 20L);
        decayTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::runDecayTick, decayInterval, decayInterval);
        long lbInterval = Math.max(40L, configs.general().leaderboardRefreshSeconds() * 20L);
        leaderboardTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::refreshLeaderboards, 40L, lbInterval);
        refreshLeaderboards();
    }

    public void stop() {
        Bukkit.getScheduler().cancelTask(playTask);
        Bukkit.getScheduler().cancelTask(decayTask);
        Bukkit.getScheduler().cancelTask(leaderboardTask);
        saveAllSync();
    }

    public void reload() {
        stop();
        start();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        PlayerRankData d = dataStore.get(p.getUniqueId(), p.getName());
        d.name = p.getName();
        d.lastActiveMillis = System.currentTimeMillis();
        d.activeSinceJoinSeconds = 0;
        if (d.lastDecayResetMillis == 0) {
            d.lastDecayResetMillis = System.currentTimeMillis();
        }
        if (d.rankId == null && !configs.mainRanks().isEmpty()) {
            d.rankId = configs.mainRanks().getFirst().id();
        }
        lastMovement.put(p.getUniqueId(), System.currentTimeMillis());
        lastLocation.put(p.getUniqueId(), p.getLocation());
        applyTagSafetyForPlayer(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        PlayerRankData d = dataStore.get(p.getUniqueId(), p.getName());
        d.lastActiveMillis = System.currentTimeMillis();
        d.activeSinceJoinSeconds = 0;
        save(p.getUniqueId());
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Location from = e.getFrom();
        Location to = e.getTo();
        if (to == null) return;
        if (!isMovementSignificant(from, to)) return;
        lastMovement.put(e.getPlayer().getUniqueId(), System.currentTimeMillis());
        lastLocation.put(e.getPlayer().getUniqueId(), to.clone());
    }

    private boolean isMovementSignificant(Location from, Location to) {
        double distanceSquared = from.toVector().setY(0).distanceSquared(to.toVector().setY(0));
        boolean moved = distanceSquared >= (configs.general().minMoveDelta() * configs.general().minMoveDelta());
        float yawDiff = Math.abs(normalizeRotationDiff(from.getYaw(), to.getYaw()));
        float pitchDiff = Math.abs(from.getPitch() - to.getPitch());
        boolean rotated = yawDiff >= configs.general().minRotationDelta() || pitchDiff >= configs.general().minRotationDelta();
        return moved || rotated;
    }

    private float normalizeRotationDiff(float from, float to) {
        float diff = (to - from) % 360.0f;
        if (diff > 180.0f) diff -= 360.0f;
        if (diff < -180.0f) diff += 360.0f;
        return diff;
    }

    private void tickPlaytime() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerRankData d = dataStore.get(p.getUniqueId(), p.getName());
            if (!isActive(p, now)) {
                continue;
            }
            long previousActiveSeconds = d.activeSinceJoinSeconds;
            d.eligiblePlaytimeSeconds++;
            d.sessionEligibleSeconds++;
            d.activeSinceJoinSeconds++;
            d.lastActiveMillis = now;

            if (!staffRank(p).isPresent()) {
                maybeAutoPromoteByPlaytime(d);
            }
            if (playerRanksGui != null) {
                playerRanksGui.refresh(p);
            }
            long protectionThreshold = configs.general().decayProtectionMinutes() * 60L;
            if (protectionThreshold > 0
                    && previousActiveSeconds < protectionThreshold
                    && d.activeSinceJoinSeconds >= protectionThreshold) {
                d.lastDecayResetMillis = now;
                d.decayStartMillis = 0;
            }
        }
    }

    private boolean isActive(Player p, long now) {
        if (!configs.general().afkEnabled()) return true;
        long last = lastMovement.getOrDefault(p.getUniqueId(), now);
        return now - last <= configs.general().afkTimeoutSeconds() * 1000L;
    }

    private void maybeAutoPromoteByPlaytime(PlayerRankData data) {
        if (configs.mainRanks().isEmpty()) return;
        if (data.rankId == null) {
            data.rankId = configs.mainRanks().getFirst().id();
        }
        for (int i = configs.mainRanks().size() - 1; i >= 0; i--) {
            RankDefinition candidate = configs.mainRanks().get(i);
            if (data.eligiblePlaytimeSeconds / 60 >= candidate.playtimeRequiredMinutes()) {
                data.rankId = candidate.id();
                return;
            }
        }
    }

    private void runDecayTick() {
        if (!configs.general().decayEnabled()) return;
        long now = System.currentTimeMillis();

        for (PlayerRankData data : dataStore.all()) {
            if (data.rankId == null) continue;
            Player online = Bukkit.getPlayer(data.uuid);
            if (online != null && staffRank(online).isPresent()) continue;

            RankDefinition rank = configs.findMain(data.rankId).orElse(null);
            if (rank == null) continue;
            if (!rank.decayEnabled()) {
                data.decayStartMillis = 0;
                continue;
            }

            long sinceReset = now - Math.max(1, data.lastDecayResetMillis);
            if (rank.decayAfterSeconds() > 0 && sinceReset >= rank.decayAfterSeconds() * 1000L && data.decayStartMillis == 0) {
                data.decayStartMillis = now;
            }

            if (data.decayStartMillis > 0 && rank.decayStepSeconds() > 0) {
                long elapsedDanger = now - data.decayStartMillis;
                if (elapsedDanger >= rank.decayStepSeconds() * 1000L) {
                    demoteOneStep(data);
                    data.decayStartMillis = 0;
                    data.lastDecayResetMillis = now;
                }
            }
        }
        dataStore.saveAsync();
    }

    private void refreshLeaderboards() {
        Map<String, Map<Integer, List<LeaderboardEntry>>> newCache = new HashMap<>();
        for (Configs.LeaderboardCategory category : configs.categories()) {
            Map<Integer, List<LeaderboardEntry>> pages = new HashMap<>();
            for (int page = 1; page <= 20; page++) {
                List<LeaderboardEntry> entries = adapter.top3(category.ajKey(), page);
                if (entries.isEmpty() && page > 1) break;
                pages.put(page, entries);
            }
            if (pages.isEmpty()) {
                pages.put(1, Collections.emptyList());
            }
            newCache.put(category.id(), pages);
        }

        leaderboardCache.clear();
        leaderboardCache.putAll(newCache);
        validateEquippedTags();
    }

    private void validateEquippedTags() {
        for (PlayerRankData data : dataStore.all()) {
            if (data.equippedTagCategory == null || data.equippedTagPosition <= 0) continue;
            boolean found = false;
            Map<Integer, List<LeaderboardEntry>> pages = leaderboardCache.get(data.equippedTagCategory);
            if (pages != null) {
                List<LeaderboardEntry> page1 = pages.getOrDefault(1, List.of());
                for (LeaderboardEntry entry : page1) {
                    if (entry.uuid().equals(data.uuid)) {
                        found = true;
                        if (entry.position() != data.equippedTagPosition) {
                            if (configs.general().autoSwapTag()) {
                                data.equippedTagPosition = entry.position();
                            } else {
                                data.equippedTagCategory = null;
                                data.equippedTagPosition = 0;
                            }
                        }
                        break;
                    }
                }
            }
            if (!found) {
                data.equippedTagCategory = null;
                data.equippedTagPosition = 0;
            }
        }
    }

    public void applyTagSafetyForPlayer(Player p) {
        PlayerRankData d = data(p);
        if (d.equippedTagCategory == null) return;
        Map<Integer, List<LeaderboardEntry>> pages = leaderboardCache.get(d.equippedTagCategory);
        List<LeaderboardEntry> entries = pages == null ? List.of() : pages.getOrDefault(1, List.of());
        LeaderboardEntry current = entries.stream().filter(e -> e.uuid().equals(p.getUniqueId())).findFirst().orElse(null);
        if (current == null) {
            d.equippedTagCategory = null;
            d.equippedTagPosition = 0;
            return;
        }
        if (current.position() != d.equippedTagPosition) {
            d.equippedTagPosition = current.position();
        }
    }

    private void demoteOneStep(PlayerRankData data) {
        List<RankDefinition> ranks = configs.mainRanks();
        for (int i = 0; i < ranks.size(); i++) {
            if (ranks.get(i).id().equalsIgnoreCase(data.rankId) && i > 0) {
                data.rankId = ranks.get(i - 1).id();
                return;
            }
        }
    }


    public void setPlayerRanksGui(PlayerRanksGui playerRanksGui) {
        this.playerRanksGui = playerRanksGui;
    }

    public Optional<RankDefinition> staffRank(Player p) {
        return configs.staffRanks().stream().filter(r -> p.hasPermission(r.staffPermission())).findFirst();
    }

    public RankDefinition displayedRank(Player p) {
        Optional<RankDefinition> staff = staffRank(p);
        if (staff.isPresent()) return staff.get();
        PlayerRankData d = dataStore.get(p.getUniqueId(), p.getName());
        RankDefinition fallback = configs.mainRanks().isEmpty() ? new RankDefinition("none", "playtime", "None", "", "&f", 0, false, 0, 0, null, "", "", "") : configs.mainRanks().getFirst();
        return configs.findMain(d.rankId).orElse(fallback);
    }

    public boolean canRankUp(Player p) {
        if (staffRank(p).isPresent()) return false;
        PlayerRankData d = dataStore.get(p.getUniqueId(), p.getName());
        RankDefinition current = configs.findMain(d.rankId).orElse(null);
        if (current == null) return false;
        List<RankDefinition> ranks = configs.mainRanks();
        for (int i = 0; i < ranks.size() - 1; i++) {
            if (ranks.get(i).id().equalsIgnoreCase(current.id())) {
                return d.eligiblePlaytimeSeconds / 60 >= ranks.get(i + 1).playtimeRequiredMinutes();
            }
        }
        return false;
    }

    public boolean rankUp(Player p) {
        if (!canRankUp(p)) return false;
        PlayerRankData data = dataStore.get(p.getUniqueId(), p.getName());
        List<RankDefinition> ranks = configs.mainRanks();
        for (int i = 0; i < ranks.size() - 1; i++) {
            if (ranks.get(i).id().equalsIgnoreCase(data.rankId)) {
                data.rankId = ranks.get(i + 1).id();
                data.decayStartMillis = 0;
                dataStore.saveAsync();
                return true;
            }
        }
        return false;
    }

    public RankDefinition nextRank(Player p) {
        PlayerRankData data = dataStore.get(p.getUniqueId(), p.getName());
        List<RankDefinition> ranks = configs.mainRanks();
        for (int i = 0; i < ranks.size() - 1; i++) {
            if (ranks.get(i).id().equalsIgnoreCase(data.rankId)) {
                return ranks.get(i + 1);
            }
        }
        return null;
    }

    public boolean isDecaying(Player p) {
        return dataStore.get(p.getUniqueId(), p.getName()).decayStartMillis > 0;
    }

    public boolean isCriticalOnDecay(Player p) {
        PlayerRankData data = data(p);
        RankDefinition rank = displayedRank(p);
        if (!configs.general().decayEnabled() || !rank.decayEnabled() || rank.decayAfterSeconds() <= 0 || rank.isStaff()) {
            return false;
        }
        if (data.decayStartMillis > 0) {
            return true;
        }
        long criticalDays = Math.max(0, plugin.getConfig().getLong("decay.critical_days", 0));
        if (criticalDays <= 0) {
            return false;
        }
        long now = System.currentTimeMillis();
        long sinceReset = now - Math.max(1, data.lastDecayResetMillis);
        long thresholdMillis = rank.decayAfterSeconds() * 1000L;
        long criticalWindowMillis = criticalDays * 86400000L;
        long remaining = thresholdMillis - sinceReset;
        return remaining > 0 && remaining <= criticalWindowMillis;
    }

    public PlayerRankData data(Player p) {
        return dataStore.get(p.getUniqueId(), p.getName());
    }

    public PlayerRankData data(OfflinePlayer offlinePlayer) {
        String fallbackName = offlinePlayer.getName() == null ? "Unknown" : offlinePlayer.getName();
        return dataStore.get(offlinePlayer.getUniqueId(), fallbackName);
    }

    public boolean rankExists(String rankId) {
        return configs.findMain(rankId).isPresent();
    }

    public List<String> allMainRankIds() {
        return configs.mainRanks().stream().map(RankDefinition::id).toList();
    }

    public boolean setRank(OfflinePlayer offlinePlayer, String rankId) {
        RankDefinition targetRank = configs.findMain(rankId).orElse(null);
        if (targetRank == null) {
            return false;
        }

        PlayerRankData data = data(offlinePlayer);
        data.rankId = targetRank.id();
        data.decayStartMillis = 0;
        data.lastDecayResetMillis = System.currentTimeMillis();

        long minimumSecondsForRank = Math.max(0L, targetRank.playtimeRequiredMinutes()) * 60L;
        if (data.eligiblePlaytimeSeconds < minimumSecondsForRank) {
            data.eligiblePlaytimeSeconds = minimumSecondsForRank;
        }
        if (data.sessionEligibleSeconds < minimumSecondsForRank) {
            data.sessionEligibleSeconds = minimumSecondsForRank;
        }

        dataStore.saveNow();
        refreshPlayerGui(offlinePlayer.getUniqueId());
        return true;
    }

    public boolean removeRank(OfflinePlayer offlinePlayer, String rankId) {
        PlayerRankData data = data(offlinePlayer);
        if (data.rankId == null || !data.rankId.equalsIgnoreCase(rankId)) {
            return false;
        }
        if (configs.mainRanks().isEmpty()) {
            data.rankId = null;
        } else {
            data.rankId = configs.mainRanks().getFirst().id();
        }
        data.decayStartMillis = 0;
        dataStore.saveAsync();
        return true;
    }

    public void addPlaytimeMinutes(OfflinePlayer offlinePlayer, int minutes) {
        PlayerRankData data = data(offlinePlayer);
        long addedSeconds = minutes * 60L;
        data.eligiblePlaytimeSeconds += addedSeconds;
        data.sessionEligibleSeconds += addedSeconds;
        maybeAutoPromoteByPlaytime(data);
        dataStore.saveNow();
        refreshPlayerGui(offlinePlayer.getUniqueId());
    }

    public void resetDecay(OfflinePlayer offlinePlayer) {
        PlayerRankData data = data(offlinePlayer);
        data.decayStartMillis = 0;
        data.lastDecayResetMillis = System.currentTimeMillis();
        data.activeSinceJoinSeconds = 0;
        dataStore.saveAsync();
    }

    public void save(UUID playerUuid) {
        Player player = Bukkit.getPlayer(playerUuid);
        String name = player != null ? player.getName() : "Unknown";
        dataStore.get(playerUuid, name);
        dataStore.saveNow();
    }

    public void saveAllSync() {
        long now = System.currentTimeMillis();
        for (Player online : Bukkit.getOnlinePlayers()) {
            PlayerRankData data = dataStore.get(online.getUniqueId(), online.getName());
            data.name = online.getName();
            data.lastActiveMillis = now;
            data.activeSinceJoinSeconds = 0;
        }
        dataStore.saveNow();
    }


    private void refreshPlayerGui(UUID playerUuid) {
        Player online = Bukkit.getPlayer(playerUuid);
        if (online != null && playerRanksGui != null) {
            playerRanksGui.refresh(online);
        }
    }

    public Configs configs() {
        return configs;
    }

    public List<LeaderboardEntry> top3(Configs.LeaderboardCategory category, int page) {
        return leaderboardCache.getOrDefault(category.id(), Map.of()).getOrDefault(page, List.of());
    }

    public boolean hasLeaderboardTagEligibility(Player p, String categoryId, int position) {
        List<LeaderboardEntry> top = leaderboardCache.getOrDefault(categoryId, Map.of()).getOrDefault(1, List.of());
        return top.stream().anyMatch(e -> e.uuid().equals(p.getUniqueId()) && e.position() == position);
    }

    public boolean equipTag(Player p, String categoryId, int pos, boolean automaticSwap) {
        if (!hasLeaderboardTagEligibility(p, categoryId, pos)) {
            return false;
        }
        PlayerRankData d = data(p);
        if (!automaticSwap && d.equippedTagCategory != null && (!d.equippedTagCategory.equalsIgnoreCase(categoryId) || d.equippedTagPosition != pos)) {
            return false;
        }
        d.equippedTagCategory = categoryId;
        d.equippedTagPosition = pos;
        dataStore.saveAsync();
        return true;
    }

    public void unequipTag(Player p) {
        PlayerRankData d = data(p);
        d.equippedTagCategory = null;
        d.equippedTagPosition = 0;
        dataStore.saveAsync();
    }

    public void setTitle(Player p, String id) {
        data(p).equippedTitleId = id;
        dataStore.saveAsync();
    }

    public void clearTitle(Player p) {
        data(p).equippedTitleId = null;
        dataStore.saveAsync();
    }

    public String titleDisplay(Player p) {
        String id = data(p).equippedTitleId;
        if (id == null) return "";
        Configs.TitleConfig t = configs.titles().get(id);
        return t == null ? "" : color(t.display());
    }

    public String titleLogoGlyphKey(Player p) {
        String id = data(p).equippedTitleId;
        if (id == null) return "";
        Configs.TitleConfig title = configs.titles().get(id);
        if (title == null) {
            return "";
        }
        if (title.nexoLogo() != null && !title.nexoLogo().isBlank()) {
            return title.nexoLogo();
        }
        if (title.nexoIcon() != null && !title.nexoIcon().isBlank()) {
            return title.nexoIcon();
        }
        return "";
    }

    public String leaderboardSuffixGlyphKey(Player p) {
        PlayerRankData d = data(p);
        if (d.equippedTagCategory == null || d.equippedTagPosition < 1) {
            return "";
        }
        Configs.LeaderboardCategory category = configs.findCategory(d.equippedTagCategory).orElse(null);
        if (category == null) {
            return "";
        }
        String logo = switch (d.equippedTagPosition) {
            case 1 -> category.nexoLogoTop1();
            case 2 -> category.nexoLogoTop2();
            default -> category.nexoLogoTop3();
        };
        if (logo != null && !logo.isBlank()) {
            return logo;
        }
        String icon = switch (d.equippedTagPosition) {
            case 1 -> category.nexoIconTop1();
            case 2 -> category.nexoIconTop2();
            default -> category.nexoIconTop3();
        };
        return icon == null ? "" : icon;
    }

    public String formatTag(Player p) {
        PlayerRankData d = data(p);
        if (d.equippedTagCategory == null || d.equippedTagPosition < 1) return "";
        Configs.LeaderboardCategory c = configs.findCategory(d.equippedTagCategory).orElse(null);
        if (c == null) return "";
        return switch (d.equippedTagPosition) {
            case 1 -> color(c.tag1());
            case 2 -> color(c.tag2());
            default -> color(c.tag3());
        };
    }

    public String rankPrefix(Player p) {
        RankDefinition rank = displayedRank(p);
        Configs.RankStyleConfig style = configs.rankStyles().get(rank.id().toLowerCase(Locale.ROOT));
        String raw = style == null ? rank.prefix() : style.prefixTemplate();
        return color(raw.replace("{rank}", color(rank.display())));
    }

    public String rankSuffix(Player p) {
        RankDefinition rank = displayedRank(p);
        Configs.RankStyleConfig style = configs.rankStyles().get(rank.id().toLowerCase(Locale.ROOT));
        String raw = style == null ? "" : style.suffixTemplate();
        return color(raw.replace("{rank}", color(rank.display())));
    }

    public String combinedDisplay(Player p) {
        String combined = (rankPrefix(p) + " " + titleDisplay(p) + " " + formatTag(p)).trim();
        return combined.replaceAll("\\s+", " ");
    }


    public boolean isAtLeast(UUID playerId, String requiredRankId) {
        if (playerId == null || requiredRankId == null) {
            return false;
        }

        List<RankDefinition> ranks = configs.mainRanks();
        if (ranks.isEmpty()) {
            return false;
        }

        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            Optional<RankDefinition> staff = staffRank(player);
            if (staff.isPresent()) {
                return staff.get().id().equalsIgnoreCase(requiredRankId);
            }
        }

        PlayerRankData data = dataStore.get(playerId, player != null ? player.getName() : "Unknown");
        String currentId = data.rankId;
        if (currentId == null) {
            currentId = ranks.getFirst().id();
        }

        int currentIndex = -1;
        int requiredIndex = -1;
        for (int i = 0; i < ranks.size(); i++) {
            String id = ranks.get(i).id();
            if (id.equalsIgnoreCase(currentId)) currentIndex = i;
            if (id.equalsIgnoreCase(requiredRankId)) requiredIndex = i;
        }

        if (requiredIndex < 0) {
            return false;
        }
        if (currentIndex < 0) {
            currentIndex = 0;
        }

        return currentIndex >= requiredIndex;
    }

    @Override
    public void openRanksViewer(Player player) {
        if (player == null || playerRanksGui == null) {
            return;
        }
        playerRanksGui.open(player);
    }

    public String color(String input) {
        return input == null ? "" : input.replace('&', '§');
    }
}
