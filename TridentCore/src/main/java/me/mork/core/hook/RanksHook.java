package me.mork.core.hook;

import me.mork.core.hooks.TridentRanksHook;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * @deprecated Use {@link TridentRanksHook}.
 */
@Deprecated(forRemoval = false)
public final class RanksHook {

    private RanksHook() {}

    public static boolean openRanks(Player player) {
        return TridentRanksHook.openRanks(player);
    }

    public static boolean isAtLeast(UUID playerId, String requiredRankId) {
        return TridentRanksHook.isAtLeast(playerId, requiredRankId);
    }
}
