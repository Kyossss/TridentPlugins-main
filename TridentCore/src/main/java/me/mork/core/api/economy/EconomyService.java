package me.mork.core.api.economy;

import java.util.UUID;
import me.mork.core.service.TridentService;

public interface EconomyService extends TridentService {
    long balance(UUID playerId, String currencyId);

    boolean has(UUID playerId, String currencyId, long amount);

    boolean deposit(UUID playerId, String currencyId, long amount);

    boolean withdraw(UUID playerId, String currencyId, long amount);
}
