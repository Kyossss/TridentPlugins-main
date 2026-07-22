package me.mork.core.event.profile;

import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class TridentProfileLoadEvent extends Event {

    private static final HandlerList handlers = new HandlerList();
    private final TridentProfile profile;

    public TridentProfileLoadEvent(TridentProfile profile) {
        this.profile = profile;
    }

    public TridentProfile getProfile() {
        return profile;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
