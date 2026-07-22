package me.mork.trident.ranks.placeholders;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.mork.trident.ranks.TridentRanks;
import me.mork.trident.ranks.model.RankDefinition;
import me.mork.trident.ranks.service.RankService;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TridentRanksExpansion extends PlaceholderExpansion {
    private static final long UNKNOWN_LOG_COOLDOWN_MS = 30_000L;

    private final TridentRanks plugin;
    private final RankService service;
    private final boolean debugUnknownPlaceholders;
    private final Map<String, Long> unknownPlaceholderLogTimes = new ConcurrentHashMap<>();

    public TridentRanksExpansion(TridentRanks plugin) {
        this.plugin = plugin;
        this.service = plugin.rankService();
        this.debugUnknownPlaceholders = plugin.getConfig().getBoolean("tridentranks.placeholders.debug", false);
    }

    @Override
    public String getIdentifier() {
        return "trident";
    }

    @Override
    public String getAuthor() {
        return String.join(", ", plugin.getDescription().getAuthors());
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, String identifier) {
        if (player == null || identifier == null || identifier.isBlank()) {
            return "";
        }

        String key = identifier.toLowerCase(Locale.ROOT);
        return switch (key) {
            case "rank_icon" -> valueOrEmpty(resolveRankIcon(player));
            case "rank_logo" -> valueOrEmpty(resolveRankLogo(player));
            case "rank_icon_glyph" -> wrapGlyph(resolveRankIcon(player));
            case "rank_logo_glyph" -> wrapGlyph(resolveRankLogo(player));
            case "leaderboard_suffix" -> valueOrEmpty(service.formatTag(player));
            case "leaderboard_suffix_glyph" -> wrapGlyph(service.leaderboardSuffixGlyphKey(player));
            case "title" -> valueOrEmpty(service.titleDisplay(player));
            case "title_logo_glyph" -> wrapGlyph(service.titleLogoGlyphKey(player));
            default -> {
                logUnknownPlaceholderIfDebug(key);
                yield "";
            }
        };
    }

    private String resolveRankIcon(Player player) {
        RankDefinition rank = service.displayedRank(player);
        if (!rank.nexoIcon().isBlank()) {
            return rank.nexoIcon();
        }
        return rank.nexoGlyph();
    }

    private String resolveRankLogo(Player player) {
        RankDefinition rank = service.displayedRank(player);
        return rank.nexoLogo();
    }

    private String wrapGlyph(String key) {
        if (key == null || key.isBlank()) {
            return "";
        }
        return "<glyph:" + key + ">";
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private void logUnknownPlaceholderIfDebug(String identifier) {
        if (!debugUnknownPlaceholders) {
            return;
        }
        long now = System.currentTimeMillis();
        long lastLogged = unknownPlaceholderLogTimes.getOrDefault(identifier, 0L);
        if (now - lastLogged < UNKNOWN_LOG_COOLDOWN_MS) {
            return;
        }
        unknownPlaceholderLogTimes.put(identifier, now);
        plugin.getLogger().info("[TridentRanks] Unknown placeholder requested: %trident_" + identifier + "%");
    }
}
