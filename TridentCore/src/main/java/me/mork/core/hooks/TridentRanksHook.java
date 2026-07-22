package me.mork.core.hooks;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;

public final class TridentRanksHook {

    private static final String RANKS_PLUGIN_NAME = "TridentRanks";

    private TridentRanksHook() {
    }

    public static boolean openRanks(Player player) {
        if (player == null) {
            return false;
        }

        Plugin ranksPlugin = Bukkit.getPluginManager().getPlugin(RANKS_PLUGIN_NAME);
        if (ranksPlugin == null || !ranksPlugin.isEnabled()) {
            return false;
        }

        if (invokePlayerMethod(ranksPlugin, "openRanks", player)) {
            return true;
        }

        if (invokePlayerMethod(ranksPlugin, "openRanksViewer", player)) {
            return true;
        }

        Object bridge = loadBridge(ranksPlugin);
        if (bridge == null) {
            return false;
        }

        if (invokePlayerMethod(bridge, "openRanks", player)) {
            return true;
        }

        return invokePlayerMethod(bridge, "openRanksViewer", player);
    }

    public static boolean isAtLeast(UUID playerId, String requiredRankId) {
        if (playerId == null || requiredRankId == null || requiredRankId.isBlank()) {
            return false;
        }

        Plugin ranksPlugin = Bukkit.getPluginManager().getPlugin(RANKS_PLUGIN_NAME);
        if (ranksPlugin == null || !ranksPlugin.isEnabled()) {
            return false;
        }

        Object bridge = loadBridge(ranksPlugin);
        if (bridge == null) {
            return false;
        }

        try {
            Method method = bridge.getClass().getMethod("isAtLeast", UUID.class, String.class);
            Object result = method.invoke(bridge, playerId, requiredRankId);
            return result instanceof Boolean b && b;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Object loadBridge(Plugin ranksPlugin) {
        try {
            Method bridgeMethod = ranksPlugin.getClass().getMethod("getRanksBridge");
            return bridgeMethod.invoke(ranksPlugin);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean invokePlayerMethod(Object target, String methodName, Player player) {
        Method method;
        try {
            method = target.getClass().getMethod(methodName, Player.class);
        } catch (NoSuchMethodException ignored) {
            return false;
        }

        try {
            method.invoke(target, player);
            return true;
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof AbstractMethodError || cause instanceof NoSuchMethodError) {
                return false;
            }
            Bukkit.getLogger().warning("[TridentCore] Failed invoking " + methodName + " on " + target.getClass().getName() + ".");
            cause.printStackTrace();
            return false;
        } catch (Throwable t) {
            Bukkit.getLogger().warning("[TridentCore] Failed invoking " + methodName + " on " + target.getClass().getName() + ".");
            t.printStackTrace();
            return false;
        }
    }
}
