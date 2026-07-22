package me.mork.core.economy;

import java.util.UUID;
import me.mork.core.api.economy.EconomyService;

public class FallbackEconomyService implements EconomyService {

    @Override
    public long balance(UUID playerId, String currencyId) {
        return 0L;
    }

    @Override
    public boolean has(UUID playerId, String currencyId, long amount) {
        return false;
    }

    @Override
    public boolean deposit(UUID playerId, String currencyId, long amount) {
        return false;
    }

    @Override
    public boolean withdraw(UUID playerId, String currencyId, long amount) {
        return false;
    }
}
