package me.mork.backpack.unlock;

import me.mork.backpack.config.model.PageDefinition;
import me.mork.backpack.config.model.TierDefinition;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class TierUnlockResolver {

    private TierUnlockResolver() {}

    /**
     * Resolves the highest consecutively unlocked tier for a page.
     * Tier progression is sequential.
     */
    public static int resolveUnlockedTier(
            PageDefinition page,
            UnlockContext ctx
    ) {
        if (page == null || ctx == null) {
            return 0;
        }

        List<TierDefinition> orderedTiers =
                page.getTiers()
                        .values()
                        .stream()
                        .sorted(Comparator.comparingInt(TierDefinition::getTier))
                        .toList();

        int highest = 0;

        for (TierDefinition tier : orderedTiers) {

            if (!UnlockRuleEvaluator.isUnlocked(
                    tier.getUnlock(),
                    ctx
            )) {
                break; // stop at first locked tier
            }

            highest = tier.getTier();
        }

        return highest;
    }
}
