package com.trident.lands.service;

import com.trident.lands.storage.achievement.AchievementRepository;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class AchievementService {

    private final AchievementRepository repository;
    private final Map<UUID, Map<String, Integer>> cache = new ConcurrentHashMap<>();

    public AchievementService(AchievementRepository repository) {
        this.repository = repository;
    }

    public CompletableFuture<Void> initialize() {
        return repository.initialize();
    }

    public CompletableFuture<Void> load(UUID player) {
        return repository.load(player).thenAccept(map -> cache.put(player, new ConcurrentHashMap<>(map)));
    }

    public int progress(UUID player, String key) {
        return cache.getOrDefault(player, Map.of()).getOrDefault(key, 0);
    }

    public CompletableFuture<Void> increment(UUID player, String key, int delta) {
        int next = progress(player, key) + delta;
        cache.computeIfAbsent(player, ignored -> new ConcurrentHashMap<>()).put(key, next);
        return repository.setProgress(player, key, next);
    }
}
