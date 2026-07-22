package com.trident.lands.claim.event;

import com.trident.lands.claim.Claim;
import org.bukkit.Chunk;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class ClaimExpandEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player actor;
    private final Claim sourceClaim;
    private final Chunk newChunk;

    public ClaimExpandEvent(Player actor, Claim sourceClaim, Chunk newChunk) {
        this.actor = actor;
        this.sourceClaim = sourceClaim;
        this.newChunk = newChunk;
    }

    public Player actor() {
        return actor;
    }

    public Claim sourceClaim() {
        return sourceClaim;
    }

    public Chunk newChunk() {
        return newChunk;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
