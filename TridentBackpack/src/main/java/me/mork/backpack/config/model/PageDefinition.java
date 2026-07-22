package me.mork.backpack.config.model;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

public class PageDefinition {

    private final int page;
    private final UnlockDefinition pageUnlock;
    private final Map<Integer, TierDefinition> tiers;

    public PageDefinition(
            int page,
            UnlockDefinition pageUnlock,
            Map<Integer, TierDefinition> tiers
    ) {
        this.page = page;
        this.pageUnlock = Objects.requireNonNull(
                pageUnlock,
                "pageUnlock cannot be null"
        );
        this.tiers = Collections.unmodifiableMap(
                Objects.requireNonNull(
                        tiers,
                        "tiers cannot be null"
                )
        );
    }

    public int getPage() {
        return page;
    }

    public UnlockDefinition getPageUnlock() {
        return pageUnlock;
    }

    /**
     * @return unmodifiable map of tier -> definition
     */
    public Map<Integer, TierDefinition> getTiers() {
        return tiers;
    }

    /**
     * Safe tier access.
     */
    public TierDefinition getTier(int tier) {
        return tiers.get(tier);
    }

    /**
     * @return highest tier number defined for this page
     */
    public int getMaxTier() {
        return tiers.keySet()
                .stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
    }
}
