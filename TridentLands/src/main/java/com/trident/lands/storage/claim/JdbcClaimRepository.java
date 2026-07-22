package com.trident.lands.storage.claim;

import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ClaimStatus;
import com.trident.lands.claim.ClaimType;
import com.trident.lands.claim.TrustRole;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public abstract class JdbcClaimRepository implements ClaimRepository {

    private final DataSource dataSource;
    private final Executor asyncExecutor;

    protected JdbcClaimRepository(DataSource dataSource, Executor asyncExecutor) {
        this.dataSource = dataSource;
        this.asyncExecutor = asyncExecutor;
    }

    protected abstract String createTableSql();

    protected abstract String createTrustsTableSql();

    protected String[] alterTableStatements() {
        return new String[]{
                "ALTER TABLE lands_claims ADD COLUMN claim_name VARCHAR(64) NOT NULL DEFAULT 'Claim'",
                "ALTER TABLE lands_claims ADD COLUMN claim_icon VARCHAR(64) NOT NULL DEFAULT 'farm'",
                "ALTER TABLE lands_claims ADD COLUMN upgrade_tier INT NOT NULL DEFAULT 1",
                "ALTER TABLE lands_claims ADD COLUMN claim_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'",
                "ALTER TABLE lands_claims ADD COLUMN unpaid_since BIGINT NOT NULL DEFAULT 0"
        };
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = dataSource.getConnection();
                 Statement statement = conn.createStatement()) {
                statement.executeUpdate(createTableSql());
                statement.executeUpdate(createTrustsTableSql());
                for (String alter : alterTableStatements()) {
                    try {
                        statement.executeUpdate(alter);
                    } catch (Exception ignored) {
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to initialize claims table", e);
            }
        }, asyncExecutor);
    }

    @Override
    public CompletableFuture<List<Claim>> loadAllClaims() {
        return CompletableFuture.supplyAsync(() -> {
            List<Claim> claims = new ArrayList<>();
            String sql = "SELECT claim_id, owner_uuid, world, chunk_x, chunk_z, created_at, claim_type, claim_name, claim_icon, upgrade_tier, claim_status, unpaid_since FROM lands_claims";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    claims.add(new Claim(
                            UUID.fromString(rs.getString("claim_id")),
                            UUID.fromString(rs.getString("owner_uuid")),
                            rs.getString("world"),
                            rs.getInt("chunk_x"),
                            rs.getInt("chunk_z"),
                            Instant.ofEpochMilli(rs.getLong("created_at")),
                            ClaimType.valueOf(rs.getString("claim_type")),
                            rs.getString("claim_name"),
                            rs.getString("claim_icon"),
                            rs.getInt("upgrade_tier"),
                            ClaimStatus.valueOf(rs.getString("claim_status")),
                            rs.getLong("unpaid_since")
                    ));
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to load claims", e);
            }
            applyTrusts(claims);
            return claims;
        }, asyncExecutor);
    }

    @Override
    public CompletableFuture<Void> insert(Claim claim) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO lands_claims (claim_id, owner_uuid, world, chunk_x, chunk_z, created_at, claim_type, claim_name, claim_icon, upgrade_tier, claim_status, unpaid_since) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, claim.claimId().toString());
                ps.setString(2, claim.ownerUUID().toString());
                ps.setString(3, claim.world());
                ps.setInt(4, claim.chunkX());
                ps.setInt(5, claim.chunkZ());
                ps.setLong(6, claim.creationTime().toEpochMilli());
                ps.setString(7, claim.claimType().name());
                ps.setString(8, claim.name());
                ps.setString(9, claim.icon());
                ps.setInt(10, claim.upgradeTier());
                ps.setString(11, claim.status().name());
                ps.setLong(12, claim.unpaidSinceEpochMillis());
                ps.executeUpdate();
            } catch (Exception e) {
                throw new RuntimeException("Failed to insert claim", e);
            }
        }, asyncExecutor);
    }

    @Override
    public CompletableFuture<Boolean> deleteByChunk(String world, int x, int z) {
        return CompletableFuture.supplyAsync(() -> {
            String deleteTrusts = """
                    DELETE FROM lands_claim_trusts WHERE claim_id IN (
                        SELECT claim_id FROM lands_claims WHERE world = ? AND chunk_x = ? AND chunk_z = ?
                    )
                    """;
            String sql = "DELETE FROM lands_claims WHERE world = ? AND chunk_x = ? AND chunk_z = ?";
            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(false);
                try (PreparedStatement ps = conn.prepareStatement(deleteTrusts)) {
                    ps.setString(1, world);
                    ps.setInt(2, x);
                    ps.setInt(3, z);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, world);
                    ps.setInt(2, x);
                    ps.setInt(3, z);
                    boolean ok = ps.executeUpdate() > 0;
                    conn.commit();
                    return ok;
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to delete claim", e);
            }
        }, asyncExecutor);
    }

    @Override
    public CompletableFuture<List<Claim>> findByOwner(UUID owner) {
        return CompletableFuture.supplyAsync(() -> {
            List<Claim> claims = new ArrayList<>();
            String sql = "SELECT claim_id, owner_uuid, world, chunk_x, chunk_z, created_at, claim_type, claim_name, claim_icon, upgrade_tier, claim_status, unpaid_since FROM lands_claims WHERE owner_uuid = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, owner.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        claims.add(new Claim(
                                UUID.fromString(rs.getString("claim_id")),
                                UUID.fromString(rs.getString("owner_uuid")),
                                rs.getString("world"),
                                rs.getInt("chunk_x"),
                                rs.getInt("chunk_z"),
                                Instant.ofEpochMilli(rs.getLong("created_at")),
                                ClaimType.valueOf(rs.getString("claim_type")),
                                rs.getString("claim_name"),
                                rs.getString("claim_icon"),
                                rs.getInt("upgrade_tier"),
                                ClaimStatus.valueOf(rs.getString("claim_status")),
                                rs.getLong("unpaid_since")
                        ));
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to load owner claims", e);
            }
            return claims;
        }, asyncExecutor);
    }

    @Override
    public CompletableFuture<Void> updateMeta(Claim claim) {
        return CompletableFuture.runAsync(() -> {
            String sql = "UPDATE lands_claims SET claim_name = ?, claim_icon = ?, upgrade_tier = ? WHERE claim_id = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, claim.name());
                ps.setString(2, claim.icon());
                ps.setInt(3, claim.upgradeTier());
                ps.setString(4, claim.claimId().toString());
                ps.executeUpdate();
            } catch (Exception e) {
                throw new RuntimeException("Failed to update claim meta", e);
            }
        }, asyncExecutor);
    }

    @Override
    public CompletableFuture<Void> updateStatus(Claim claim) {
        return CompletableFuture.runAsync(() -> {
            String sql = "UPDATE lands_claims SET claim_status = ?, unpaid_since = ? WHERE claim_id = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, claim.status().name());
                ps.setLong(2, claim.unpaidSinceEpochMillis());
                ps.setString(3, claim.claimId().toString());
                ps.executeUpdate();
            } catch (Exception e) {
                throw new RuntimeException("Failed to update claim status", e);
            }
        }, asyncExecutor);
    }

    @Override
    public CompletableFuture<Void> replaceTrusts(Claim claim) {
        return CompletableFuture.runAsync(() -> {
            String delete = "DELETE FROM lands_claim_trusts WHERE claim_id = ?";
            String insert = "INSERT INTO lands_claim_trusts (claim_id, target_uuid, role) VALUES (?, ?, ?)";
            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    try (PreparedStatement ps = conn.prepareStatement(delete)) {
                        ps.setString(1, claim.claimId().toString());
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = conn.prepareStatement(insert)) {
                        for (var entry : claim.trusts().entrySet()) {
                            ps.setString(1, claim.claimId().toString());
                            ps.setString(2, entry.getKey().toString());
                            ps.setString(3, entry.getValue().name());
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                    conn.commit();
                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to save claim trusts", e);
            }
        }, asyncExecutor);
    }

    private void applyTrusts(List<Claim> claims) {
        if (claims.isEmpty()) {
            return;
        }
        Map<UUID, Claim> byId = new HashMap<>();
        for (Claim c : claims) {
            byId.put(c.claimId(), c);
        }
        String sql = "SELECT claim_id, target_uuid, role FROM lands_claim_trusts";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                UUID claimId = UUID.fromString(rs.getString("claim_id"));
                Claim claim = byId.get(claimId);
                if (claim != null) {
                    claim.trusts().put(
                            UUID.fromString(rs.getString("target_uuid")),
                            TrustRole.valueOf(rs.getString("role"))
                    );
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load claim trusts", e);
        }
    }
}
