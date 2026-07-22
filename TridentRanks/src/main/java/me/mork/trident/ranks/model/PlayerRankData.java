package me.mork.trident.ranks.model;

import java.util.UUID;

public class PlayerRankData {
    public UUID uuid;
    public String name;
    public String rankId;
    public long eligiblePlaytimeSeconds;
    public long lastActiveMillis;
    public long sessionEligibleSeconds;
    public long lastDecayResetMillis;
    public long decayStartMillis;
    public long activeSinceJoinSeconds;
    public String equippedTitleId;
    public String equippedTagCategory;
    public int equippedTagPosition;
}
