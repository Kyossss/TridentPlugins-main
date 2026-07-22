package me.mork.backpack.state;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class BackpackTierState {

    private final Map<Integer, Integer> unlockedTiers = new HashMap<>();

    /**
     * Returns the unlocked tier for a page.
     * Defaults to 0 (no tiers unlocked).
     */
    public int getUnlockedTier(int page) {
        if (page < 1) return 0;
        return unlockedTiers.getOrDefault(page, 0);
    }

    /**
     * Sets the unlocked tier for a page.
     * Tier progression is monotonic (cannot decrease).
     */
    public void setUnlockedTier(int page, int tier) {

        if (page < 1) {
            throw new IllegalArgumentException(
                    "Page number must be >= 1"
            );
        }

        if (tier < 0) {
            throw new IllegalArgumentException(
                    "Tier must be >= 0"
            );
        }

        int current = unlockedTiers.getOrDefault(page, 0);
        if (tier < current) {
            return; // prevent regression
        }

        unlockedTiers.put(page, tier);
    }
    public int getUnlockedRows(int page) {
        return Math.max(1, getUnlockedTier(page));
    }
    public void clearPage(int page) {
        if (page < 1) return;
        unlockedTiers.remove(page);
    }

    public void clear() {
        unlockedTiers.clear();
    }

    /**
     * Returns an immutable view of all unlocked tiers.
     */
    public Map<Integer, Integer> getAll() {
        return Collections.unmodifiableMap(unlockedTiers);
    }
}
