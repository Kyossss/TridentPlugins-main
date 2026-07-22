package com.trident.lands.storage.log;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class JdbcClaimLogRepository implements ClaimLogRepository {

    private final DataSource dataSource;
    private final Executor executor;

    public JdbcClaimLogRepository(DataSource dataSource, Executor executor) {
        this.dataSource = dataSource;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                    CREATE TABLE IF NOT EXISTS lands_claim_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        claim_id VARCHAR(36) NOT NULL,
                        actor_uuid VARCHAR(36) NOT NULL,
                        action_name VARCHAR(64) NOT NULL,
                        world VARCHAR(64) NOT NULL,
                        block_x INT NOT NULL,
                        block_y INT NOT NULL,
                        block_z INT NOT NULL,
                        logged_at BIGINT NOT NULL
                    )
                    """;
            String mysqlSql = """
                    CREATE TABLE IF NOT EXISTS lands_claim_logs (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        claim_id VARCHAR(36) NOT NULL,
                        actor_uuid VARCHAR(36) NOT NULL,
                        action_name VARCHAR(64) NOT NULL,
                        world VARCHAR(64) NOT NULL,
                        block_x INT NOT NULL,
                        block_y INT NOT NULL,
                        block_z INT NOT NULL,
                        logged_at BIGINT NOT NULL,
                        KEY ix_claim_logs_claim (claim_id),
                        KEY ix_claim_logs_time (logged_at)
                    )
                    """;
            try (Connection conn = dataSource.getConnection();
                 Statement statement = conn.createStatement()) {
                try {
                    statement.executeUpdate(sql);
                } catch (Exception ignored) {
                    statement.executeUpdate(mysqlSql);
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to initialize claim logs table", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> insert(ClaimLogEntry entry) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                    INSERT INTO lands_claim_logs (claim_id, actor_uuid, action_name, world, block_x, block_y, block_z, logged_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, entry.claimId().toString());
                ps.setString(2, entry.actorUuid().toString());
                ps.setString(3, entry.action());
                ps.setString(4, entry.world());
                ps.setInt(5, entry.blockX());
                ps.setInt(6, entry.blockY());
                ps.setInt(7, entry.blockZ());
                ps.setLong(8, entry.timestamp().toEpochMilli());
                ps.executeUpdate();
            } catch (Exception e) {
                throw new RuntimeException("Failed to insert claim log", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<List<ClaimLogEntry>> latest(UUID claimId, int limit) {
        return CompletableFuture.supplyAsync(() -> {
            List<ClaimLogEntry> list = new ArrayList<>();
            String sql = """
                    SELECT claim_id, actor_uuid, action_name, world, block_x, block_y, block_z, logged_at
                    FROM lands_claim_logs
                    WHERE claim_id = ?
                    ORDER BY logged_at DESC
                    LIMIT ?
                    """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, claimId.toString());
                ps.setInt(2, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new ClaimLogEntry(
                                UUID.fromString(rs.getString("claim_id")),
                                UUID.fromString(rs.getString("actor_uuid")),
                                rs.getString("action_name"),
                                rs.getString("world"),
                                rs.getInt("block_x"),
                                rs.getInt("block_y"),
                                rs.getInt("block_z"),
                                Instant.ofEpochMilli(rs.getLong("logged_at"))
                        ));
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to read claim logs", e);
            }
            return list;
        }, executor);
    }
}
