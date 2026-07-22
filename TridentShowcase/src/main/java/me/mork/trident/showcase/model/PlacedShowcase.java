package me.mork.trident.showcase.model;

import java.util.Objects;
import java.util.UUID;
import org.bukkit.Location;

public final class PlacedShowcase {

    private final UUID placementId;
    private final String catalogKey;
    private final Location location;
    private UUID entityId;

    public PlacedShowcase(UUID placementId, String catalogKey, Location location, UUID entityId) {
        this.placementId = Objects.requireNonNull(placementId, "placementId");
        this.catalogKey = Objects.requireNonNull(catalogKey, "catalogKey");
        this.location = Objects.requireNonNull(location, "location").clone();
        this.entityId = entityId;
    }

    public UUID placementId() {
        return placementId;
    }

    public String catalogKey() {
        return catalogKey;
    }

    public Location location() {
        return location.clone();
    }

    public UUID entityId() {
        return entityId;
    }

    public void setEntityId(UUID entityId) {
        this.entityId = entityId;
    }
}
