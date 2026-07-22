package me.mork.backpack.unlock;

import me.mork.backpack.config.model.PageDefinition;

import java.util.Objects;

public final class PageUnlockResolver {

    private PageUnlockResolver() {}

    public static boolean isPageUnlocked(
            PageDefinition page,
            UnlockContext ctx
    ) {
        if (page == null || ctx == null) {
            return false;
        }

        return UnlockRuleEvaluator.isUnlocked(
                page.getPageUnlock(),
                ctx
        );
    }
}
