package me.mork.trident.ranks.leaderboard;

import me.clip.placeholderapi.PlaceholderAPI;
import me.mork.trident.ranks.config.Configs;
import me.mork.trident.ranks.model.LeaderboardEntry;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AjLeaderboardAdapter {
    private final Configs.GeneralConfig general;

    public AjLeaderboardAdapter(JavaPlugin plugin, Configs.GeneralConfig general) {
        this.general = general;
    }

    public List<LeaderboardEntry> top3(String ajKey, int page) {
        List<LeaderboardEntry> result = new ArrayList<>();
        if (!general.hooksUseAjLeaderboards() || Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return result;
        }
        for (int i = 1; i <= 3; i++) {
            String name = apply("%ajlb_lb_" + ajKey + "_" + page + "_" + i + "_name%");
            String value = apply("%ajlb_lb_" + ajKey + "_" + page + "_" + i + "_value%");
            if (name == null || name.isBlank() || name.contains("%")) {
                name = apply("%ajlb_lb_" + ajKey + "_" + i + "_name%");
                value = apply("%ajlb_lb_" + ajKey + "_" + i + "_value%");
            }
            if (name == null || name.isBlank() || name.contains("%")) continue;
            OfflinePlayer off = Bukkit.getOfflinePlayer(name);
            UUID uuid = off.getUniqueId();
            result.add(new LeaderboardEntry(uuid, name, value == null ? "0" : value, i));
        }
        return result;
    }

    private String apply(String placeholder) {
        return PlaceholderAPI.setPlaceholders(null, placeholder);
    }
}
