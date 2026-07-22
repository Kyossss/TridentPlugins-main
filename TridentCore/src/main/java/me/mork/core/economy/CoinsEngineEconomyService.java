package me.mork.core.economy;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import me.mork.core.api.economy.EconomyService;
import su.nightexpress.coinsengine.api.CoinsEngineAPI;
import su.nightexpress.coinsengine.api.currency.Currency;

public class CoinsEngineEconomyService implements EconomyService {

    private static final double EPSILON = 1.0E-9;

    private final Logger logger;
    private final Set<String> warnedCurrencies = ConcurrentHashMap.newKeySet();

    private CoinsEngineEconomyService(Logger logger) {
        this.logger = logger;
    }

    public static EconomyService create(Logger logger) {
        return new CoinsEngineEconomyService(logger);
    }

    @Override
    public long balance(UUID playerId, String currencyId) {
        Currency currency = resolveCurrency(currencyId);
        if (currency == null) {
            return 0L;
        }
        double balance = CoinsEngineAPI.getBalance(playerId, currency);
        return Math.max(0L, (long) Math.floor(balance + EPSILON));
    }

    @Override
    public boolean has(UUID playerId, String currencyId, long amount) {
        Currency currency = resolveCurrency(currencyId);
        if (currency == null) {
            return false;
        }
        double balance = CoinsEngineAPI.getBalance(playerId, currency);
        return balance + EPSILON >= amount;
    }

    @Override
    public boolean deposit(UUID playerId, String currencyId, long amount) {
        Currency currency = resolveCurrency(currencyId);
        if (currency == null) {
            return false;
        }
        try {
            CoinsEngineAPI.addBalance(playerId, currencyId, (double) amount);
            return true;
        } catch (Exception ex) {
            logger.warning("CoinsEngine deposit call failed for currency '" + currencyId + "'.");
            return false;
        }
    }

    @Override
    public boolean withdraw(UUID playerId, String currencyId, long amount) {
        Currency currency = resolveCurrency(currencyId);
        if (currency == null) {
            return false;
        }
        double balance = CoinsEngineAPI.getBalance(playerId, currency);
        if (balance + EPSILON < amount) {
            return false;
        }
        try {
            CoinsEngineAPI.removeBalance(playerId, currencyId, (double) amount);
            return true;
        } catch (Exception ex) {
            logger.warning("CoinsEngine withdraw call failed for currency '" + currencyId + "'.");
            return false;
        }
    }

    private Currency resolveCurrency(String currencyId) {
        if (currencyId == null || currencyId.isBlank()) {
            warnMissingCurrency(currencyId);
            return null;
        }
        Currency currency = CoinsEngineAPI.getCurrency(currencyId);
        if (currency == null) {
            warnMissingCurrency(currencyId);
        }
        return currency;
    }

    private void warnMissingCurrency(String currencyId) {
        String key = currencyId == null || currencyId.isBlank() ? "<invalid>" : currencyId;
        if (warnedCurrencies.add(key)) {
            logger.warning("CoinsEngine currency '" + key + "' was not found.");
        }
    }
}
