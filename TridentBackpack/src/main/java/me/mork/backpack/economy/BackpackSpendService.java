package me.mork.backpack.economy;

import me.mork.backpack.config.model.UnlockDefinition;
import me.mork.backpack.config.model.UnlockType;
import me.mork.backpack.unlock.UnlockContext;

import java.util.Objects;

/**
 * Handles cost validation and spending for backpack unlocks.
 *
 * This class is intentionally logic-only.
 * Actual economy hooks are implemented later.
 */
public final class BackpackSpendService {

    private BackpackSpendService() {}

    /**
     * Checks whether the player can afford the unlock.
     */
    public static boolean canSpend(
            UnlockDefinition unlock,
            UnlockContext ctx
    ) {
        Objects.requireNonNull(unlock, "unlock cannot be null");
        Objects.requireNonNull(ctx, "unlock context cannot be null");

        return switch (unlock.getType()) {
            case FREE -> true;

            case PEARL ->
                    ctx.getPearls() >= unlock.getCost();

            case SHELL ->
                    ctx.getShells() >= unlock.getCost();

            case RANK ->
                    true; // rank already validated elsewhere
        };
    }

    /**
     * Applies the cost of an unlock.
     *
     * Currently a NO-OP by design.
     * This method exists to prevent logic duplication
     * once economy hooks are implemented.
     */
    public static void spend(
            UnlockDefinition unlock,
            UnlockContext ctx
    ) {
        Objects.requireNonNull(unlock, "unlock cannot be null");
        Objects.requireNonNull(ctx, "unlock context cannot be null");

        // Intentionally empty.
        // Implement currency deduction here later.
    }
}
