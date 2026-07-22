package me.mork.backpack.unlock;

import me.mork.backpack.config.model.PageDefinition;
import me.mork.backpack.config.model.TierDefinition;

import java.util.Objects;

/**
 * Handles validation of tier unlock attempts.
 * Does NOT mutate or persist state.
 */
public final class TierUnlockService {

    private TierUnlockService() {}

    public static TierUnlockResult attemptUnlock(
            PageDefinition page,
            int targetTier,
            int currentUnlockedTier,
            UnlockContext ctx
    ) {
        if (page == null || ctx == null) {
            return TierUnlockResult.REQUIREMENTS_NOT_MET;
        }

        if (targetTier < 1 || currentUnlockedTier < 0) {
            return TierUnlockResult.NOT_UNLOCKED;
        }

        // Already unlocked
        if (targetTier <= currentUnlockedTier) {
            return TierUnlockResult.ALREADY_UNLOCKED;
        }

        // Enforce sequential unlock (no skipping)
        if (targetTier != currentUnlockedTier + 1) {
            return TierUnlockResult.NOT_UNLOCKED;
        }

        TierDefinition tier =
                page.getTiers().get(targetTier);

        if (tier == null) {
            return TierUnlockResult.NOT_UNLOCKED;
        }

        boolean meetsRequirements =
                UnlockRuleEvaluator.isUnlocked(
                        tier.getUnlock(),
                        ctx
                );

        return meetsRequirements
                ? TierUnlockResult.CAN_UNLOCK
                : TierUnlockResult.REQUIREMENTS_NOT_MET;
    }
}
