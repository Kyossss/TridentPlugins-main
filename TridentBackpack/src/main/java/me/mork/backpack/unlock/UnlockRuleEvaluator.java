package me.mork.backpack.unlock;

import me.mork.backpack.config.model.UnlockDefinition;

public final class UnlockRuleEvaluator {

    private UnlockRuleEvaluator() {}

    public static boolean isUnlocked(
            UnlockDefinition unlock,
            UnlockContext ctx
    ) {
        if (unlock == null || ctx == null) {
            return false;
        }

        return switch (unlock.getType()) {
            case FREE -> true;
            case PEARL -> ctx.getPearls() >= unlock.getCost();
            case SHELL -> ctx.getShells() >= unlock.getCost();
            case RANK -> ctx.hasRequiredRank(unlock.getRank());
        };
    }
}
