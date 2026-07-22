package com.trident.lands.claim.event;

import com.trident.lands.claim.Claim;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class PlayerLeaveClaimEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final Claim claim;

    public PlayerLeaveClaimEvent(Player player, Claim claim) {
        this.player = player;
        this.claim = claim;
    }

    public Player player() {
        return player;
    }

    public Claim claim() {
        return claim;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
