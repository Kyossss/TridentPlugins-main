package com.trident.lands.migration.steps;

import com.trident.lands.migration.MigrationStep;

import javax.sql.DataSource;

public final class V1InitialMetadataMigration implements MigrationStep {
    @Override
    public int targetVersion() {
        return 1;
    }

    @Override
    public String name() {
        return "Initial schema metadata";
    }

    @Override
    public void migrate(DataSource dataSource) {
        // Reserved for initial version markers and importer hooks.
    }
}
