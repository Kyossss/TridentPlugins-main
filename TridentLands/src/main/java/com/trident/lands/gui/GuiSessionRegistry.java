package com.trident.lands.gui;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class GuiSessionRegistry {

    private final Map<UUID, Map<Integer, Consumer<Player>>> clickHandlers = new ConcurrentHashMap<>();

    public void register(Player player, Map<Integer, Consumer<Player>> handlers) {
        clickHandlers.put(player.getUniqueId(), handlers);
    }

    public Consumer<Player> getHandler(Player player, int slot) {
        Map<Integer, Consumer<Player>> handlers = clickHandlers.get(player.getUniqueId());
        if (handlers == null) {
            return null;
        }
        return handlers.get(slot);
    }

    public void remove(Player player) {
        clickHandlers.remove(player.getUniqueId());
    }
}
