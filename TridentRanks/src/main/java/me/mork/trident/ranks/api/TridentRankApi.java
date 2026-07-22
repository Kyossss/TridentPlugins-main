package me.mork.trident.ranks.api;

import org.bukkit.entity.Player;

import java.util.UUID;

public interface TridentRankApi {
    boolean isAtLeast(UUID playerId, String requiredRankId);

    /**
     * Stable entrypoint for opening the main ranks viewer UI.
     */
    void openRanksViewer(Player player);

    /**
     * Backwards-compatible alias for older integrations.
     */
    default void openRanks(Player player) {
        openRanksViewer(player);
    }
}
