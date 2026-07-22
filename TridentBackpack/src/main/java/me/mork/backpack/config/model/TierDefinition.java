package me.mork.backpack.config.model;

import java.util.Objects;

public class TierDefinition {

    private final int tier;
    private final UnlockDefinition unlock;
    private final TierFeatures features;

    public TierDefinition(
            int tier,
            UnlockDefinition unlock,
            TierFeatures features
    ) {
        if (tier < 1) {
            throw new IllegalArgumentException(
                    "tier must be >= 1"
            );
        }

        this.tier = tier;
        this.unlock = Objects.requireNonNull(
                unlock,
                "unlock cannot be null"
        );
        this.features = Objects.requireNonNull(
                features,
                "features cannot be null"
        );
    }

    public int getTier() {
        return tier;
    }

    public UnlockDefinition getUnlock() {
        return unlock;
    }

    public TierFeatures getFeatures() {
        return features;
    }

    /**
     * Convenience access for UI / logic.
     */
    public int getSlots() {
        return features.getSlots();
    }

    /* ========================= */
    /* === RANK REQUIREMENT === */
    /* ========================= */

    /**
     * @return required rank ID for this tier, or null if none
     */
    public String getRequiredRank() {
        return unlock.getRequiredRank();
    }
}
