package me.mork.backpack.config.model;

import java.util.Objects;

public final class UnlockDefinition {

    private final UnlockType type;
    private final int cost;
    private final String rank;

    public UnlockDefinition(
            UnlockType type,
            int cost,
            String rank
    ) {
        this.type = Objects.requireNonNull(
                type,
                "unlock type cannot be null"
        );

        // ✅ DEFAULT INITIALIZATION (IMPORTANT)
        int resolvedCost = 0;
        String resolvedRank = null;

        switch (type) {
            case FREE -> {
                // defaults are correct
            }

            case PEARL, SHELL -> {
                if (cost <= 0) {
                    throw new IllegalArgumentException(
                            type + " unlock requires cost > 0"
                    );
                }
                resolvedCost = cost;
            }

            case RANK -> {
                if (rank == null || rank.isBlank()) {
                    throw new IllegalArgumentException(
                            "RANK unlock requires a rank name"
                    );
                }
                resolvedRank = rank;
            }
        }

        this.cost = resolvedCost;
        this.rank = resolvedRank;
    }

    public UnlockType getType() {
        return type;
    }

    /**
     * Valid only for PEARL / SHELL unlocks.
     */
    public int getCost() {
        return cost;
    }

    /**
     * Valid only for RANK unlocks.
     */
    public String getRank() {
        return rank;
    }

    /* ========================= */
    /* === ALIAS FOR NEW CODE === */
    /* ========================= */

    /**
     * @return required rank ID if this is a RANK unlock, otherwise null
     */
    public String getRequiredRank() {
        return type == UnlockType.RANK ? rank : null;
    }

    /* ========================= */
    /* === HELPERS === */
    /* ========================= */

    public boolean isFree() {
        return type == UnlockType.FREE;
    }

    public boolean isCurrency() {
        return type == UnlockType.PEARL || type == UnlockType.SHELL;
    }

    public boolean isRank() {
        return type == UnlockType.RANK;
    }

    @Override
    public String toString() {
        return "UnlockDefinition{" +
                "type=" + type +
                ", cost=" + cost +
                ", rank='" + rank + '\'' +
                '}';
    }
}
