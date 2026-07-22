package com.trident.lands.migration;

import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Comparator;
import java.util.List;

public final class MigrationManager {

    private final JavaPlugin plugin;
    private final DataSource dataSource;
    private final List<MigrationStep> steps;

    public MigrationManager(JavaPlugin plugin, DataSource dataSource, List<MigrationStep> steps) {
        this.plugin = plugin;
        this.dataSource = dataSource;
        this.steps = steps.stream().sorted(Comparator.comparingInt(MigrationStep::targetVersion)).toList();
    }

    public void runMigrations() {
        try {
            ensureMetaTable();
            int current = readVersion();
            for (MigrationStep step : steps) {
                if (step.targetVersion() <= current) {
                    continue;
                }
                plugin.getLogger().info("[Migration] Applying v" + step.targetVersion() + " - " + step.name());
                try {
                    step.migrate(dataSource);
                    writeVersion(step.targetVersion());
                    current = step.targetVersion();
                } catch (Exception e) {
                    plugin.getLogger().severe("[Migration] Failed at " + step.name() + ": " + e.getMessage());
                    throw e;
                }
            }
            plugin.getLogger().info("[Migration] Schema version " + current);
        } catch (Exception e) {
            throw new RuntimeException("Migration failed", e);
        }
    }

    private void ensureMetaTable() throws Exception {
        String sql = """
                CREATE TABLE IF NOT EXISTS lands_meta (
                    meta_key VARCHAR(64) PRIMARY KEY,
                    meta_value VARCHAR(255) NOT NULL
                )
                """;
        try (Connection conn = dataSource.getConnection();
             Statement statement = conn.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private int readVersion() throws Exception {
        String sql = "SELECT meta_value FROM lands_meta WHERE meta_key = 'schema_version'";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return Integer.parseInt(rs.getString("meta_value"));
            }
        }
        writeVersion(0);
        return 0;
    }

    private void writeVersion(int version) throws Exception {
        String sqlite = """
                INSERT INTO lands_meta (meta_key, meta_value)
                VALUES ('schema_version', ?)
                ON CONFLICT (meta_key) DO UPDATE SET meta_value = excluded.meta_value
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlite)) {
            ps.setString(1, String.valueOf(version));
            ps.executeUpdate();
        } catch (Exception sqliteEx) {
            String mysql = """
                    INSERT INTO lands_meta (meta_key, meta_value)
                    VALUES ('schema_version', ?)
                    ON DUPLICATE KEY UPDATE meta_value = VALUES(meta_value)
                    """;
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(mysql)) {
                ps.setString(1, String.valueOf(version));
                ps.executeUpdate();
            }
        }
    }
}
