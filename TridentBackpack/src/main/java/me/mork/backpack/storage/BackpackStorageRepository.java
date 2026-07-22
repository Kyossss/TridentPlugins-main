package me.mork.backpack.storage;

import me.mork.backpack.state.BackpackStorageState;
import org.bukkit.Bukkit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

public final class BackpackStorageRepository {

    private final Connection connection;

    public BackpackStorageRepository(Connection connection) {
        this.connection = connection;
    }

    public void save(UUID uuid, BackpackStorageState state) {
        byte[] data = BackpackStorageSerializer.serialize(state);

        try (PreparedStatement ps = connection.prepareStatement(
                "REPLACE INTO backpack_storage (uuid, data) VALUES (?, ?)"
        )) {
            ps.setString(1, uuid.toString());
            ps.setBytes(2, data);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to save backpack storage", e);
        }
    }

    public BackpackStorageState load(UUID uuid) {

        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT data FROM backpack_storage WHERE uuid = ?"
        )) {
            ps.setString(1, uuid.toString());

            ResultSet rs = ps.executeQuery();

            if (!rs.next()) {
                Bukkit.getLogger().info("[DEBUG] No backpack storage for " + uuid);
                return new BackpackStorageState(); // 🔑 NEVER null
            }

            byte[] data = rs.getBytes("data");

            if (data == null || data.length == 0) {
                Bukkit.getLogger().warning("[DEBUG] Empty storage blob for " + uuid);
                return new BackpackStorageState();
            }

            Bukkit.getLogger().info("[DEBUG] Loaded backpack storage for " + uuid);
            return BackpackStorageSerializer.deserialize(data);

        } catch (Exception e) {
            Bukkit.getLogger().severe("[ERROR] Failed loading backpack storage for " + uuid);
            e.printStackTrace();
            return new BackpackStorageState(); // 🔑 FAIL SAFE
        }
    }

}
