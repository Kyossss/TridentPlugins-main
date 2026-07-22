package com.trident.lands.storage.achievement;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface AchievementRepository {

    CompletableFuture<Void> initialize();

    CompletableFuture<Map<String, Integer>> load(UUID player);

    CompletableFuture<Void> setProgress(UUID player, String key, int progress);
}
