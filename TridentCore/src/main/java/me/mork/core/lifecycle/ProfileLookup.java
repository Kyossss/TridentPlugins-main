package me.mork.core.lifecycle;

import java.util.Collection;
import java.util.UUID;

public interface ProfileLookup {
    TridentProfile getProfile(UUID uuid);
    Collection<TridentProfile> getAllProfiles();
}
