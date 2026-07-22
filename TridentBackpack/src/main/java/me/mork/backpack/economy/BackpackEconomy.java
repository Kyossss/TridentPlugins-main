package me.mork.backpack.economy;

import me.mork.core.api.TridentCoreApi;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

public final class BackpackEconomy {

    private BackpackEconomy() {}

    public record BalanceResult(
            boolean available,
            int balance,
            String message
    ) {}

    public record WithdrawResult(
            boolean success,
            String message
    ) {}

    public static BalanceResult getBalance(
            TridentCoreApi core,
            UUID uuid,
            String currency
    ) {
        Object economy = economy(core);
        if (economy == null) {
            return new BalanceResult(false, 0, economyUnavailable());
        }

        try {
            Method method = findMethod(
                    economy,
                    "getBalance",
                    UUID.class,
                    String.class
            );
            if (method == null) {
                method = findMethod(
                        economy,
                        "balance",
                        UUID.class,
                        String.class
                );
            }

            if (method == null) {
                return new BalanceResult(false, 0, economyUnavailable());
            }

            Object result = method.invoke(economy, uuid, currency);
            Integer balance = toInt(result);
            if (balance == null) {
                return new BalanceResult(false, 0, economyUnavailable());
            }

            return new BalanceResult(true, balance, null);
        } catch (Throwable t) {
            return new BalanceResult(false, 0, economyUnavailable());
        }
    }

    public static WithdrawResult withdraw(
            TridentCoreApi core,
            UUID uuid,
            String currency,
            int amount
    ) {
        Object economy = economy(core);
        if (economy == null) {
            return new WithdrawResult(false, economyUnavailable());
        }

        try {
            Method method = findWithdrawMethod(economy);
            if (method == null) {
                return new WithdrawResult(false, economyUnavailable());
            }

            Object result = invokeWithdraw(
                    economy,
                    method,
                    uuid,
                    currency,
                    amount
            );

            if (result == null) {
                return new WithdrawResult(true, null);
            }

            if (result instanceof Boolean boolResult) {
                return boolResult
                        ? new WithdrawResult(true, null)
                        : new WithdrawResult(false, economyUnavailable());
            }

            Boolean success = extractSuccess(result);
            if (success != null) {
                return success
                        ? new WithdrawResult(true, null)
                        : new WithdrawResult(false, economyUnavailable());
            }

            return new WithdrawResult(false, economyUnavailable());
        } catch (Throwable t) {
            return new WithdrawResult(false, economyUnavailable());
        }
    }

    private static Object economy(TridentCoreApi core) {
        if (core == null) return null;
        try {
            return core.economy();
        } catch (Throwable t) {
            return null;
        }
    }

    private static Method findWithdrawMethod(Object economy) {
        Method method = findMethod(
                economy,
                "withdraw",
                UUID.class,
                String.class,
                int.class
        );
        if (method != null) return method;

        method = findMethod(
                economy,
                "withdraw",
                UUID.class,
                String.class,
                Integer.class
        );
        if (method != null) return method;

        method = findMethod(
                economy,
                "withdraw",
                UUID.class,
                String.class,
                long.class
        );
        if (method != null) return method;

        method = findMethod(
                economy,
                "withdraw",
                UUID.class,
                String.class,
                Long.class
        );
        if (method != null) return method;

        method = findMethod(
                economy,
                "withdraw",
                UUID.class,
                String.class,
                double.class
        );
        if (method != null) return method;

        method = findMethod(
                economy,
                "withdraw",
                UUID.class,
                String.class,
                Double.class
        );
        if (method != null) return method;

        return findMethod(
                economy,
                "withdraw",
                UUID.class,
                String.class,
                float.class
        );
    }

    private static Object invokeWithdraw(
            Object economy,
            Method method,
            UUID uuid,
            String currency,
            int amount
    ) throws Exception {
        Class<?>[] types = method.getParameterTypes();
        if (types.length == 3) {
            Class<?> amountType = types[2];
            if (amountType == int.class || amountType == Integer.class) {
                return method.invoke(economy, uuid, currency, amount);
            }
            if (amountType == long.class || amountType == Long.class) {
                return method.invoke(economy, uuid, currency, (long) amount);
            }
            if (amountType == double.class || amountType == Double.class) {
                return method.invoke(economy, uuid, currency, (double) amount);
            }
            if (amountType == float.class || amountType == Float.class) {
                return method.invoke(economy, uuid, currency, (float) amount);
            }
        }
        return method.invoke(economy, uuid, currency, amount);
    }

    private static Method findMethod(
            Object economy,
            String name,
            Class<?>... types
    ) {
        if (economy == null) return null;
        try {
            return economy.getClass().getMethod(name, types);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static Integer toInt(Object result) {
        if (result == null) return null;
        if (result instanceof Number number) {
            return Math.max(0, (int) Math.floor(number.doubleValue()));
        }
        if (result instanceof Optional<?> optional) {
            Object value = optional.orElse(null);
            if (value instanceof Number number) {
                return Math.max(0, (int) Math.floor(number.doubleValue()));
            }
        }
        return null;
    }

    private static Boolean extractSuccess(Object result) {
        try {
            Method method = result.getClass().getMethod("isSuccess");
            Object value = method.invoke(result);
            if (value instanceof Boolean bool) {
                return bool;
            }
        } catch (Throwable ignored) {
            // ignore
        }
        try {
            Method method = result.getClass().getMethod("success");
            Object value = method.invoke(result);
            if (value instanceof Boolean bool) {
                return bool;
            }
        } catch (Throwable ignored) {
            // ignore
        }
        try {
            Method method = result.getClass().getMethod("wasSuccessful");
            Object value = method.invoke(result);
            if (value instanceof Boolean bool) {
                return bool;
            }
        } catch (Throwable ignored) {
            // ignore
        }
        return null;
    }

    private static String economyUnavailable() {
        return "§cEconomy is unavailable right now.";
    }
}
