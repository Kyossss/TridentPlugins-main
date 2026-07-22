package com.trident.lands.storage.antigrief;

import java.util.concurrent.CompletableFuture;

public interface AntiGriefLogRepository {

    CompletableFuture<Void> initialize();

    CompletableFuture<Void> log(String world, int x, int y, int z, java.util.UUID actor, String type, int count);
}
