package com.trident.lands.claim.event;

import com.trident.lands.claim.Claim;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class ClaimCreateEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player actor;
    private final Claim claim;

    public ClaimCreateEvent(Player actor, Claim claim) {
        this.actor = actor;
        this.claim = claim;
    }

    public Player actor() {
        return actor;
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
