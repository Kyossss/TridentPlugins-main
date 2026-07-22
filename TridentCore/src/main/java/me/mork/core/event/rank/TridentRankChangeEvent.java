package me.mork.core.event.rank;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class TridentRankChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerId;
    private final String oldRank;
    private final String newRank;

    public TridentRankChangeEvent(@NotNull UUID playerId, @NotNull String oldRank, @NotNull String newRank) {
        this.playerId = playerId;
        this.oldRank = oldRank;
        this.newRank = newRank;
    }

    public @NotNull UUID getPlayerId() {
        return playerId;
    }

    public @NotNull String getOldRank() {
        return oldRank;
    }

    public @NotNull String getNewRank() {
        return newRank;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
