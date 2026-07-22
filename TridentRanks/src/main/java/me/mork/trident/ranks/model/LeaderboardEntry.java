package me.mork.trident.ranks.model;

import java.util.UUID;

public record LeaderboardEntry(UUID uuid, String name, String value, int position) {
}
