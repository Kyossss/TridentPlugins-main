package com.trident.lands.storage.market;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class JdbcMarketplaceRepository implements MarketplaceRepository {

    private final DataSource dataSource;
    private final Executor executor;

    public JdbcMarketplaceRepository(DataSource dataSource, Executor executor) {
        this.dataSource = dataSource;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                    CREATE TABLE IF NOT EXISTS lands_marketplace (
                        claim_id VARCHAR(36) PRIMARY KEY,
                        owner_uuid VARCHAR(36) NOT NULL,
                        price DOUBLE NOT NULL,
                        listed_at BIGINT NOT NULL
                    )
                    """;
            try (Connection conn = dataSource.getConnection();
                 Statement statement = conn.createStatement()) {
                statement.executeUpdate(sql);
            } catch (Exception e) {
                throw new RuntimeException("Failed to initialize marketplace table", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> upsert(MarketListing listing) {
        return CompletableFuture.runAsync(() -> {
            String sqlite = """
                    INSERT INTO lands_marketplace (claim_id, owner_uuid, price, listed_at)
                    VALUES (?, ?, ?, ?)
                    ON CONFLICT (claim_id) DO UPDATE SET owner_uuid = excluded.owner_uuid, price = excluded.price, listed_at = excluded.listed_at
                    """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sqlite)) {
                ps.setString(1, listing.claimId().toString());
                ps.setString(2, listing.ownerUuid().toString());
                ps.setDouble(3, listing.price());
                ps.setLong(4, listing.listedAt().toEpochMilli());
                ps.executeUpdate();
            } catch (Exception sqliteEx) {
                String mysql = """
                        INSERT INTO lands_marketplace (claim_id, owner_uuid, price, listed_at)
                        VALUES (?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE owner_uuid = VALUES(owner_uuid), price = VALUES(price), listed_at = VALUES(listed_at)
                        """;
                try (Connection conn = dataSource.getConnection();
                     PreparedStatement ps = conn.prepareStatement(mysql)) {
                    ps.setString(1, listing.claimId().toString());
                    ps.setString(2, listing.ownerUuid().toString());
                    ps.setDouble(3, listing.price());
                    ps.setLong(4, listing.listedAt().toEpochMilli());
                    ps.executeUpdate();
                } catch (Exception e) {
                    throw new RuntimeException("Failed to upsert marketplace listing", e);
                }
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Optional<MarketListing>> findByClaim(UUID claimId) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT claim_id, owner_uuid, price, listed_at FROM lands_marketplace WHERE claim_id = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, claimId.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(new MarketListing(
                                UUID.fromString(rs.getString("claim_id")),
                                UUID.fromString(rs.getString("owner_uuid")),
                                rs.getDouble("price"),
                                Instant.ofEpochMilli(rs.getLong("listed_at"))
                        ));
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to load marketplace listing", e);
            }
            return Optional.empty();
        }, executor);
    }

    @Override
    public CompletableFuture<Void> deleteByClaim(UUID claimId) {
        return CompletableFuture.runAsync(() -> {
            String sql = "DELETE FROM lands_marketplace WHERE claim_id = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, claimId.toString());
                ps.executeUpdate();
            } catch (Exception e) {
                throw new RuntimeException("Failed to delete marketplace listing", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<List<MarketListing>> all() {
        return CompletableFuture.supplyAsync(() -> {
            List<MarketListing> list = new ArrayList<>();
            String sql = "SELECT claim_id, owner_uuid, price, listed_at FROM lands_marketplace ORDER BY listed_at DESC";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new MarketListing(
                            UUID.fromString(rs.getString("claim_id")),
                            UUID.fromString(rs.getString("owner_uuid")),
                            rs.getDouble("price"),
                            Instant.ofEpochMilli(rs.getLong("listed_at"))
                    ));
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to read marketplace listings", e);
            }
            return list;
        }, executor);
    }
}
