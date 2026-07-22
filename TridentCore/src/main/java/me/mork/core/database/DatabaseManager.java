package me.mork.core.database;

import me.mork.core.TridentCore;
import me.mork.core.api.DatabaseProvider;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseManager implements DatabaseProvider {

    private final TridentCore plugin;
    private Connection connection;

    public DatabaseManager(TridentCore plugin) {
        this.plugin = plugin;
    }

    public void init() {
        try {
            File file = new File(plugin.getDataFolder(), "trident.db");
            file.getParentFile().mkdirs();

            connection = DriverManager.getConnection(
                    "jdbc:sqlite:" + file.getAbsolutePath()
            );

        } catch (SQLException e) {
            throw new RuntimeException("Failed to connect to SQLite", e);
        }
    }

    /**
     * Exposed to feature plugins (Backpack, Ranks, etc.)
     */
    @Override
    public Connection getConnection() {
        return connection;
    }

    public void shutdown() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {}
    }
}
