package com.trident.lands.alliance;

import java.util.UUID;

public record ClaimAllianceInvite(
        UUID fromClaimId,
        UUID toClaimId,
        UUID inviter,
        UUID invitee
) {
}
