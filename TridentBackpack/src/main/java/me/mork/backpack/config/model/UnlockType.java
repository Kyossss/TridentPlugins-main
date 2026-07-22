package me.mork.backpack.config.model;

/**
 * Defines how a tier or page is unlocked.
 */
public enum UnlockType {

    FREE,
    PEARL,
    SHELL,
    RANK;

    public boolean isFree() {
        return this == FREE;
    }

    public boolean isCurrency() {
        return this == PEARL || this == SHELL;
    }

    public boolean isRank() {
        return this == RANK;
    }
}
