package com.trident.lands.storage.alliance;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class JdbcAllianceRepository implements AllianceRepository {

    private final DataSource dataSource;
    private final Executor executor;

    public JdbcAllianceRepository(DataSource dataSource, Executor executor) {
        this.dataSource = dataSource;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                    CREATE TABLE IF NOT EXISTS lands_alliances (
                        claim_a VARCHAR(36) NOT NULL,
                        claim_b VARCHAR(36) NOT NULL,
                        created_at BIGINT NOT NULL,
                        PRIMARY KEY (claim_a, claim_b)
                    )
                    """;
            try (Connection connection = dataSource.getConnection();
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate(sql);
            } catch (Exception e) {
                throw new RuntimeException("Failed to initialize alliances table", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> create(UUID firstClaim, UUID secondClaim) {
        return CompletableFuture.runAsync(() -> {
            UUID a = firstClaim.compareTo(secondClaim) < 0 ? firstClaim : secondClaim;
            UUID b = firstClaim.compareTo(secondClaim) < 0 ? secondClaim : firstClaim;
            String sqlite = """
                    INSERT INTO lands_alliances (claim_a, claim_b, created_at)
                    VALUES (?, ?, ?)
                    ON CONFLICT (claim_a, claim_b) DO NOTHING
                    """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sqlite)) {
                ps.setString(1, a.toString());
                ps.setString(2, b.toString());
                ps.setLong(3, System.currentTimeMillis());
                ps.executeUpdate();
            } catch (Exception sqliteEx) {
                String mysql = """
                        INSERT IGNORE INTO lands_alliances (claim_a, claim_b, created_at)
                        VALUES (?, ?, ?)
                        """;
                try (Connection conn = dataSource.getConnection();
                     PreparedStatement ps = conn.prepareStatement(mysql)) {
                    ps.setString(1, a.toString());
                    ps.setString(2, b.toString());
                    ps.setLong(3, System.currentTimeMillis());
                    ps.executeUpdate();
                } catch (Exception e) {
                    throw new RuntimeException("Failed to create alliance", e);
                }
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> remove(UUID firstClaim, UUID secondClaim) {
        return CompletableFuture.runAsync(() -> {
            UUID a = firstClaim.compareTo(secondClaim) < 0 ? firstClaim : secondClaim;
            UUID b = firstClaim.compareTo(secondClaim) < 0 ? secondClaim : firstClaim;
            String sql = "DELETE FROM lands_alliances WHERE claim_a = ? AND claim_b = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, a.toString());
                ps.setString(2, b.toString());
                ps.executeUpdate();
            } catch (Exception e) {
                throw new RuntimeException("Failed to remove alliance", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<List<UUID>> alliedClaims(UUID claimId) {
        return CompletableFuture.supplyAsync(() -> {
            List<UUID> allies = new ArrayList<>();
            String sql = "SELECT claim_a, claim_b FROM lands_alliances WHERE claim_a = ? OR claim_b = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, claimId.toString());
                ps.setString(2, claimId.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        UUID a = UUID.fromString(rs.getString("claim_a"));
                        UUID b = UUID.fromString(rs.getString("claim_b"));
                        allies.add(a.equals(claimId) ? b : a);
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to load alliances", e);
            }
            return allies;
        }, executor);
    }
}
