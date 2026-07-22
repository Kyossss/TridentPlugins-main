package com.trident.lands.storage.achievement;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class JdbcAchievementRepository implements AchievementRepository {

    private final DataSource dataSource;
    private final Executor executor;

    public JdbcAchievementRepository(DataSource dataSource, Executor executor) {
        this.dataSource = dataSource;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                    CREATE TABLE IF NOT EXISTS lands_achievements (
                        player_uuid VARCHAR(36) NOT NULL,
                        achievement_key VARCHAR(64) NOT NULL,
                        progress INT NOT NULL,
                        PRIMARY KEY (player_uuid, achievement_key)
                    )
                    """;
            try (Connection conn = dataSource.getConnection();
                 Statement statement = conn.createStatement()) {
                statement.executeUpdate(sql);
            } catch (Exception e) {
                throw new RuntimeException("Failed to initialize achievements table", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Map<String, Integer>> load(UUID player) {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Integer> map = new HashMap<>();
            String sql = "SELECT achievement_key, progress FROM lands_achievements WHERE player_uuid = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, player.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        map.put(rs.getString("achievement_key"), rs.getInt("progress"));
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to load achievements", e);
            }
            return map;
        }, executor);
    }

    @Override
    public CompletableFuture<Void> setProgress(UUID player, String key, int progress) {
        return CompletableFuture.runAsync(() -> {
            String sqlite = """
                    INSERT INTO lands_achievements (player_uuid, achievement_key, progress)
                    VALUES (?, ?, ?)
                    ON CONFLICT (player_uuid, achievement_key) DO UPDATE SET progress = excluded.progress
                    """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sqlite)) {
                ps.setString(1, player.toString());
                ps.setString(2, key);
                ps.setInt(3, progress);
                ps.executeUpdate();
            } catch (Exception sqliteEx) {
                String mysql = """
                        INSERT INTO lands_achievements (player_uuid, achievement_key, progress)
                        VALUES (?, ?, ?)
                        ON DUPLICATE KEY UPDATE progress = VALUES(progress)
                        """;
                try (Connection conn = dataSource.getConnection();
                     PreparedStatement ps = conn.prepareStatement(mysql)) {
                    ps.setString(1, player.toString());
                    ps.setString(2, key);
                    ps.setInt(3, progress);
                    ps.executeUpdate();
                } catch (Exception e) {
                    throw new RuntimeException("Failed to save achievement progress", e);
                }
            }
        }, executor);
    }
}
