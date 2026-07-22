package com.trident.lands.storage.flag;

import com.trident.lands.claim.ClaimFlag;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ClaimFlagRepository {

    CompletableFuture<Void> initialize();

    CompletableFuture<Map<ClaimFlag, Boolean>> loadFlags(UUID claimId);

    CompletableFuture<Void> setFlag(UUID claimId, ClaimFlag flag, boolean value);
}
