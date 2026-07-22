package me.mork.backpack.unlock;


import java.util.Objects;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * Immutable context used to evaluate unlock rules.
 */
public final class UnlockContext {

    private final UUID uuid;
    private final BiPredicate<UUID, String> rankCheck;
    private final int pearls;
    private final int shells;

    public UnlockContext(
            UUID uuid,
            BiPredicate<UUID, String> rankCheck,
            int pearls,
            int shells
    ) {
        this.uuid = Objects.requireNonNull(uuid, "uuid cannot be null");
        this.rankCheck = rankCheck; // may be null if ranks disabled
        this.pearls = Math.max(0, pearls);
        this.shells = Math.max(0, shells);
    }

    public UUID getUuid() {
        return uuid;
    }

    public int getPearls() {
        return pearls;
    }

    public int getShells() {
        return shells;
    }

    /* ========================= */
    /* === RANK CHECK === */
    /* ========================= */

    public boolean hasRequiredRank(String requiredRank) {
        if (rankCheck == null || requiredRank == null) {
            return false;
        }
        return rankCheck.test(uuid, requiredRank);
    }
}
