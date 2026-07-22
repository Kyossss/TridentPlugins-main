package me.mork.core.event.profile;

import me.mork.core.lifecycle.TridentProfile;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public class TridentProfileUnloadEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final TridentProfile profile;

    public TridentProfileUnloadEvent(@NotNull TridentProfile profile) {
        this.profile = profile;
    }

    @NotNull
    public TridentProfile getProfile() {
        return profile;
    }

    @Override
    @NotNull
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
