package com.trident.lands.storage.claim;

import javax.sql.DataSource;
import java.util.concurrent.Executor;

public final class MysqlClaimRepository extends JdbcClaimRepository {

    public MysqlClaimRepository(DataSource dataSource, Executor asyncExecutor) {
        super(dataSource, asyncExecutor);
    }

    @Override
    protected String createTableSql() {
        return """
                CREATE TABLE IF NOT EXISTS lands_claims (
                    claim_id VARCHAR(36) PRIMARY KEY,
                    owner_uuid VARCHAR(36) NOT NULL,
                    world VARCHAR(64) NOT NULL,
                    chunk_x INT NOT NULL,
                    chunk_z INT NOT NULL,
                    created_at BIGINT NOT NULL,
                    claim_type VARCHAR(20) NOT NULL,
                    claim_name VARCHAR(64) NOT NULL DEFAULT 'Claim',
                    claim_icon VARCHAR(64) NOT NULL DEFAULT 'GRASS_BLOCK',
                    upgrade_tier INT NOT NULL DEFAULT 1,
                    claim_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                    unpaid_since BIGINT NOT NULL DEFAULT 0,
                    UNIQUE KEY ux_claim_chunk (world, chunk_x, chunk_z),
                    KEY ix_claim_owner (owner_uuid)
                )
                """;
    }

    @Override
    protected String createTrustsTableSql() {
        return """
                CREATE TABLE IF NOT EXISTS lands_claim_trusts (
                    claim_id VARCHAR(36) NOT NULL,
                    target_uuid VARCHAR(36) NOT NULL,
                    role VARCHAR(20) NOT NULL,
                    PRIMARY KEY (claim_id, target_uuid),
                    KEY ix_trust_target (target_uuid)
                )
                """;
    }
}
