package com.trident.lands.storage.log;

import java.time.Instant;
import java.util.UUID;

public record ClaimLogEntry(
        UUID claimId,
        UUID actorUuid,
        String action,
        String world,
        int blockX,
        int blockY,
        int blockZ,
        Instant timestamp
) {
}
