package com.trident.lands.storage.market;

import java.time.Instant;
import java.util.UUID;

public record MarketListing(
        UUID claimId,
        UUID ownerUuid,
        double price,
        Instant listedAt
) {
}
