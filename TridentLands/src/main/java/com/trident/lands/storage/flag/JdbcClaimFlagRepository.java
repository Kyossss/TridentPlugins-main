package com.trident.lands.storage.flag;

import com.trident.lands.claim.ClaimFlag;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class JdbcClaimFlagRepository implements ClaimFlagRepository {

    private final DataSource dataSource;
    private final Executor executor;

    public JdbcClaimFlagRepository(DataSource dataSource, Executor executor) {
        this.dataSource = dataSource;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                    CREATE TABLE IF NOT EXISTS lands_claim_flags (
                        claim_id VARCHAR(36) NOT NULL,
                        flag_name VARCHAR(64) NOT NULL,
                        flag_value BOOLEAN NOT NULL,
                        PRIMARY KEY (claim_id, flag_name)
                    )
                    """;
            try (Connection conn = dataSource.getConnection();
                 Statement statement = conn.createStatement()) {
                statement.executeUpdate(sql);
            } catch (Exception e) {
                throw new RuntimeException("Failed to initialize flags table", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Map<ClaimFlag, Boolean>> loadFlags(UUID claimId) {
        return CompletableFuture.supplyAsync(() -> {
            Map<ClaimFlag, Boolean> map = new EnumMap<>(ClaimFlag.class);
            String sql = "SELECT flag_name, flag_value FROM lands_claim_flags WHERE claim_id = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, claimId.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        map.put(ClaimFlag.valueOf(rs.getString("flag_name")), rs.getBoolean("flag_value"));
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to load claim flags", e);
            }
            return map;
        }, executor);
    }

    @Override
    public CompletableFuture<Void> setFlag(UUID claimId, ClaimFlag flag, boolean value) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                    INSERT INTO lands_claim_flags (claim_id, flag_name, flag_value)
                    VALUES (?, ?, ?)
                    ON CONFLICT (claim_id, flag_name) DO UPDATE SET flag_value = excluded.flag_value
                    """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, claimId.toString());
                ps.setString(2, flag.name());
                ps.setBoolean(3, value);
                ps.executeUpdate();
            } catch (Exception sqliteEx) {
                String mysqlSql = """
                        INSERT INTO lands_claim_flags (claim_id, flag_name, flag_value)
                        VALUES (?, ?, ?)
                        ON DUPLICATE KEY UPDATE flag_value = VALUES(flag_value)
                        """;
                try (Connection conn = dataSource.getConnection();
                     PreparedStatement ps = conn.prepareStatement(mysqlSql)) {
                    ps.setString(1, claimId.toString());
                    ps.setString(2, flag.name());
                    ps.setBoolean(3, value);
                    ps.executeUpdate();
                } catch (Exception e) {
                    throw new RuntimeException("Failed to save claim flag", e);
                }
            }
        }, executor);
    }
}
