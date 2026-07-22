package com.trident.lands.migration;

import javax.sql.DataSource;

public interface MigrationStep {

    int targetVersion();

    String name();

    void migrate(DataSource dataSource) throws Exception;
}
