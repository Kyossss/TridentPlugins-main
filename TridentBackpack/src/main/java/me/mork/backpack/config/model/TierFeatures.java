package me.mork.backpack.config.model;

public final class TierFeatures {

    private final int slots;
    private final boolean autoPickup;
    private final boolean keepOnDeath;

    public TierFeatures(
            int slots,
            boolean autoPickup,
            boolean keepOnDeath
    ) {
        if (slots < 0) {
            throw new IllegalArgumentException(
                    "slots must be >= 0"
            );
        }

        this.slots = slots;
        this.autoPickup = autoPickup;
        this.keepOnDeath = keepOnDeath;
    }

    public int getSlots() {
        return slots;
    }

    public boolean isAutoPickup() {
        return autoPickup;
    }

    public boolean isKeepOnDeath() {
        return keepOnDeath;
    }

    @Override
    public String toString() {
        return "TierFeatures{" +
                "slots=" + slots +
                ", autoPickup=" + autoPickup +
                ", keepOnDeath=" + keepOnDeath +
                '}';
    }
}
