package me.mork.backpack.unlock;

/**
 * Result of a tier unlock attempt.
 */
public enum TierUnlockResult {

    /** Tier is already unlocked */
    ALREADY_UNLOCKED,

    /** Previous tier has not been unlocked */
    NOT_UNLOCKED,

    /** Player does not meet the unlock requirements */
    REQUIREMENTS_NOT_MET,

    /** Tier can be unlocked */
    CAN_UNLOCK;

    public boolean canUnlock() {
        return this == CAN_UNLOCK;
    }

    public boolean isBlocked() {
        return this != CAN_UNLOCK;
    }
}
