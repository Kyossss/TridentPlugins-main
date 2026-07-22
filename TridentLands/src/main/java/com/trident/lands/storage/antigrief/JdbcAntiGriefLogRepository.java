package com.trident.lands.storage.antigrief;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class JdbcAntiGriefLogRepository implements AntiGriefLogRepository {

    private final DataSource dataSource;
    private final Executor executor;

    public JdbcAntiGriefLogRepository(DataSource dataSource, Executor executor) {
        this.dataSource = dataSource;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                    CREATE TABLE IF NOT EXISTS lands_antigrief_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        world VARCHAR(64) NOT NULL,
                        block_x INT NOT NULL,
                        block_y INT NOT NULL,
                        block_z INT NOT NULL,
                        actor_uuid VARCHAR(36) NOT NULL,
                        type VARCHAR(32) NOT NULL,
                        action_count INT NOT NULL,
                        created_at BIGINT NOT NULL
                    )
                    """;
            String mysql = """
                    CREATE TABLE IF NOT EXISTS lands_antigrief_logs (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        world VARCHAR(64) NOT NULL,
                        block_x INT NOT NULL,
                        block_y INT NOT NULL,
                        block_z INT NOT NULL,
                        actor_uuid VARCHAR(36) NOT NULL,
                        type VARCHAR(32) NOT NULL,
                        action_count INT NOT NULL,
                        created_at BIGINT NOT NULL
                    )
                    """;
            try (Connection conn = dataSource.getConnection();
                 Statement statement = conn.createStatement()) {
                try {
                    statement.executeUpdate(sql);
                } catch (Exception ignored) {
                    statement.executeUpdate(mysql);
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to initialize antigrief logs table", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> log(String world, int x, int y, int z, UUID actor, String type, int count) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                    INSERT INTO lands_antigrief_logs (world, block_x, block_y, block_z, actor_uuid, type, action_count, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, world);
                ps.setInt(2, x);
                ps.setInt(3, y);
                ps.setInt(4, z);
                ps.setString(5, actor.toString());
                ps.setString(6, type);
                ps.setInt(7, count);
                ps.setLong(8, System.currentTimeMillis());
                ps.executeUpdate();
            } catch (Exception e) {
                throw new RuntimeException("Failed to save antigrief log", e);
            }
        }, executor);
    }
}
