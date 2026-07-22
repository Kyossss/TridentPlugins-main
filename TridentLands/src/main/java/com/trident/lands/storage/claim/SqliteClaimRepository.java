package com.trident.lands.storage.claim;

import javax.sql.DataSource;
import java.util.concurrent.Executor;

public final class SqliteClaimRepository extends JdbcClaimRepository {

    public SqliteClaimRepository(DataSource dataSource, Executor asyncExecutor) {
        super(dataSource, asyncExecutor);
    }

    @Override
    protected String createTableSql() {
        return """
                CREATE TABLE IF NOT EXISTS lands_claims (
                    claim_id TEXT PRIMARY KEY,
                    owner_uuid TEXT NOT NULL,
                    world TEXT NOT NULL,
                    chunk_x INTEGER NOT NULL,
                    chunk_z INTEGER NOT NULL,
                    created_at INTEGER NOT NULL,
                    claim_type TEXT NOT NULL,
                    claim_name TEXT NOT NULL DEFAULT 'Claim',
                    claim_icon TEXT NOT NULL DEFAULT 'GRASS_BLOCK',
                    upgrade_tier INTEGER NOT NULL DEFAULT 1,
                    claim_status TEXT NOT NULL DEFAULT 'ACTIVE',
                    unpaid_since INTEGER NOT NULL DEFAULT 0,
                    UNIQUE(world, chunk_x, chunk_z)
                )
                """;
    }

    @Override
    protected String createTrustsTableSql() {
        return """
                CREATE TABLE IF NOT EXISTS lands_claim_trusts (
                    claim_id TEXT NOT NULL,
                    target_uuid TEXT NOT NULL,
                    role TEXT NOT NULL,
                    PRIMARY KEY (claim_id, target_uuid)
                )
                """;
    }
}
