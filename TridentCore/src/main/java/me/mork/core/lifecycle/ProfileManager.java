package me.mork.core.lifecycle;

import me.mork.core.TridentCore;
import me.mork.core.event.profile.TridentProfileLoadEvent;
import me.mork.core.event.profile.TridentProfileUnloadEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ProfileManager implements ProfileLookup {

    private final TridentCore plugin;
    private final Map<UUID, TridentProfile> profiles = new ConcurrentHashMap<>();

    public ProfileManager(TridentCore plugin) {
        this.plugin = plugin;
    }

    public void init() {
        Bukkit.getOnlinePlayers().forEach(this::load);
        Bukkit.getPluginManager().registerEvents(
                new PlayerLifecycleListener(this),
                plugin
        );
    }

    public void shutdown() {
        profiles.values().forEach(profile ->
                Bukkit.getPluginManager().callEvent(
                        new TridentProfileUnloadEvent(profile)
                )
        );
        profiles.clear();
    }

    public TridentProfile load(Player player) {
        TridentProfile profile = new TridentProfile(
                player.getUniqueId(),
                player.getName()
        );
        profiles.put(player.getUniqueId(), profile);

        Bukkit.getPluginManager().callEvent(
                new TridentProfileLoadEvent(profile)
        );
        return profile;
    }

    public void unload(Player player) {
        TridentProfile profile = profiles.remove(player.getUniqueId());
        if (profile != null) {
            Bukkit.getPluginManager().callEvent(
                    new TridentProfileUnloadEvent(profile)
            );
        }
    }

    public TridentProfile get(Player player) {
        return profiles.get(player.getUniqueId());
    }

    /* ========================= */
    /* === ProfileLookup API === */
    /* ========================= */

    @Override
    public TridentProfile getProfile(UUID uuid) {
        return profiles.get(uuid);
    }

    @Override
    public Collection<TridentProfile> getAllProfiles() {
        return Collections.unmodifiableCollection(profiles.values());
    }
}
