package com.trident.lands.api;

import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimFlag;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

public interface FlagService {

    CompletableFuture<Void> setFlag(Claim claim, ClaimFlag flag, boolean value);

    boolean getFlag(Claim claim, ClaimFlag flag);

    void applyDefaults(Claim claim);

    CompletableFuture<Void> loadFlags(Claim claim);

    Map<ClaimFlag, Boolean> getFlags(Claim claim);
}
