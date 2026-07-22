package com.trident.lands.storage;

import com.trident.lands.config.LandsConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.io.File;

public final class Database {

    private final HikariDataSource dataSource;
    private final DatabaseType type;

    public Database(JavaPlugin plugin, LandsConfig.DatabaseSettings settings) {
        this.type = DatabaseType.from(settings.type());
        HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("TridentLandsPool");
        hikari.setMaximumPoolSize(settings.mysql().poolSize());

        if (type == DatabaseType.SQLITE) {
            File dbFile = new File(plugin.getDataFolder(), settings.sqliteFile());
            hikari.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            hikari.setMaximumPoolSize(1);
            hikari.setConnectionInitSql("PRAGMA journal_mode=WAL; PRAGMA synchronous=NORMAL;");
        } else {
            String url = "jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true".formatted(
                    settings.mysql().host(),
                    settings.mysql().port(),
                    settings.mysql().database()
            );
            hikari.setJdbcUrl(url);
            hikari.setUsername(settings.mysql().username());
            hikari.setPassword(settings.mysql().password());
        }
        this.dataSource = new HikariDataSource(hikari);
    }

    public DataSource dataSource() {
        return dataSource;
    }

    public DatabaseType type() {
        return type;
    }

    public void close() {
        dataSource.close();
    }
}
