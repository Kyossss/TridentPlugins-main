package me.mork.trident.ranks.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.mork.trident.ranks.TridentRanks;
import me.mork.trident.ranks.config.Configs;
import me.mork.trident.ranks.model.RankDefinition;
import me.mork.trident.ranks.service.RankService;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Locale;

public class TridentRanksExpansion extends PlaceholderExpansion {
    private final TridentRanks plugin;
    private final RankService service;
    private final Configs configs;

    public TridentRanksExpansion(TridentRanks plugin, RankService service, Configs configs) {
        this.plugin = plugin;
        this.service = service;
        this.configs = configs;
    }

    @Override public String getIdentifier() { return "tridentranks"; }
    @Override public String getAuthor() { return "M0rkkk"; }
    @Override public String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (!(player instanceof Player p)) return "";
        String key = params.toLowerCase(Locale.ROOT);
        RankDefinition rank = service.displayedRank(p);
        RankDefinition staff = service.staffRank(p).orElse(null);

        Configs.PlaceholderConfig k = configs.placeholders();
        if (key.equals(k.rankId().toLowerCase(Locale.ROOT))) return rank.id();
        if (key.equals(k.rankName().toLowerCase(Locale.ROOT))) return service.color(rank.display());
        if (key.equals(k.staffRankId().toLowerCase(Locale.ROOT))) return staff == null ? "" : staff.id();
        if (key.equals(k.staffRankName().toLowerCase(Locale.ROOT))) return staff == null ? "" : service.color(staff.display());
        if (key.equals(k.title().toLowerCase(Locale.ROOT))) return service.titleDisplay(p);
        if (key.equals(k.tag().toLowerCase(Locale.ROOT))) return service.formatTag(p);
        if (key.equals(k.prefix().toLowerCase(Locale.ROOT))) return service.rankPrefix(p);
        if (key.equals(k.suffix().toLowerCase(Locale.ROOT))) return service.rankSuffix(p);
        if (key.equals(k.combined().toLowerCase(Locale.ROOT))) return service.combinedDisplay(p);
        if (key.equals(k.decaying().toLowerCase(Locale.ROOT))) return service.isDecaying(p) ? "true" : "false";

        return switch (key) {
            case "rank", "rank_name" -> service.color(rank.display());
            case "rank_id" -> rank.id();
            case "rank_prefix" -> service.rankPrefix(p);
            case "rank_suffix" -> service.rankSuffix(p);
            case "title" -> service.titleDisplay(p);
            case "tag" -> service.formatTag(p);
            case "combined" -> service.combinedDisplay(p);
            case "decay_state" -> service.isDecaying(p) ? "DECAYING" : "SAFE";
            case "playtime" -> String.valueOf(service.data(p).eligiblePlaytimeSeconds);
            default -> "";
        };
    }
}
