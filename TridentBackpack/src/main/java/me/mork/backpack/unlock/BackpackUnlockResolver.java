package me.mork.backpack.unlock;

import me.mork.backpack.config.BackpackConfig;
import me.mork.backpack.config.model.PageDefinition;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Resolves current unlock progress based on rules and context.
 * Does NOT mutate or persist state.
 */
public final class BackpackUnlockResolver {

    private final BackpackConfig config;

    public BackpackUnlockResolver(BackpackConfig config) {
        this.config = Objects.requireNonNull(
                config,
                "BackpackConfig cannot be null"
        );
    }

    /**
     * Resolves the highest unlocked tier for each unlocked page.
     *
     * @return immutable map of page -> highest unlocked tier
     */
    public Map<Integer, Integer> resolveAll(UnlockContext ctx) {
        Objects.requireNonNull(ctx, "UnlockContext cannot be null");

        Map<Integer, Integer> unlocked = new HashMap<>();

        for (PageDefinition page : config.getPages().values()) {

            if (!PageUnlockResolver.isPageUnlocked(page, ctx)) {
                continue;
            }

            int tier =
                    TierUnlockResolver.resolveUnlockedTier(page, ctx);

            unlocked.put(page.getPage(), tier);
        }

        return Collections.unmodifiableMap(unlocked);
    }

    /**
     * Resolves the highest unlocked tier for a specific page.
     */
    public int resolveTierForPage(int page, UnlockContext ctx) {
        Objects.requireNonNull(ctx, "UnlockContext cannot be null");

        if (page < 1) return 0;

        PageDefinition def = config.getPage(page);
        if (def == null) return 0;

        if (!PageUnlockResolver.isPageUnlocked(def, ctx)) {
            return 0;
        }

        return TierUnlockResolver.resolveUnlockedTier(def, ctx);
    }
}
