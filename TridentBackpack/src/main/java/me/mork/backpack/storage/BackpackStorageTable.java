package me.mork.backpack.storage;

import org.bukkit.Bukkit;

import java.sql.Connection;
import java.sql.Statement;

public final class BackpackStorageTable {

    private final Connection connection;

    public BackpackStorageTable(Connection connection) {
        this.connection = connection;
    }

    public void init() {
        try (Statement st = connection.createStatement()) {
            st.execute("""
            CREATE TABLE IF NOT EXISTS backpack_storage (
                uuid TEXT PRIMARY KEY,
                data BLOB NOT NULL
            )
        """);
            Bukkit.getLogger().info("[DEBUG] backpack_storage table ensured");
        } catch (Exception e) {
            Bukkit.getLogger().severe("[ERROR] Failed creating backpack_storage table");
            e.printStackTrace();
        }
    }
}
