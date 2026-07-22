package me.mork.core.economy;

import me.mork.core.api.economy.EconomyService;
import org.bukkit.entity.Player;

import java.text.NumberFormat;
import java.util.Locale;

public final class CoinsEngineBalanceHelper {

    private CoinsEngineBalanceHelper() {
    }

    public static long getBalance(Player player, EconomyService economyService, String currencyId) {
        if (player == null || economyService == null || currencyId == null || currencyId.isBlank()) {
            return -1L;
        }
        if (!isCoinsEngineBacked(economyService)) {
            return -1L;
        }
        return Math.max(0L, economyService.balance(player.getUniqueId(), currencyId));
    }

    public static String formatBalance(long value) {
        if (value < 0L) {
            return "§7N/A";
        }
        return NumberFormat.getIntegerInstance(Locale.US).format(value);
    }

    public static boolean isCoinsEngineBacked(EconomyService economyService) {
        if (economyService == null) {
            return false;
        }
        return !economyService.getClass().getSimpleName().toLowerCase(Locale.ROOT).contains("fallback");
    }
}
