package me.mork.backpack.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

public final class BackpackTierTable {

    private BackpackTierTable() {}

    public static void init(Connection connection) {
        Objects.requireNonNull(connection, "connection");
        String sql = """
            CREATE TABLE IF NOT EXISTS backpack_tiers (
                uuid TEXT NOT NULL,
                page INTEGER NOT NULL,
                tier INTEGER NOT NULL,
                PRIMARY KEY (uuid, page)
            )
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.execute();

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to create backpack_tiers table",
                    e
            );
        }
    }

    /**
     * Loads highest unlocked tier for a page.
     * Should be called only during profile load.
     */
    public static int load(
            UUID uuid,
            int page,
            Connection connection,
            Logger logger
    ) {

        Objects.requireNonNull(uuid, "uuid cannot be null");
        Objects.requireNonNull(connection, "connection");

        if (page < 1) {
            throw new IllegalArgumentException(
                    "page must be >= 1"
            );
        }

        String sql = """
            SELECT tier FROM backpack_tiers
            WHERE uuid = ? AND page = ?
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, uuid.toString());
            stmt.setInt(2, page);

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("tier");
            }

        } catch (Exception e) {
            if (logger != null) {
                logger.severe(
                        "Failed to load backpack tier for "
                                + uuid + ", page " + page
                );
            }
            e.printStackTrace();
        }

        return 0; // default tier
    }

    /**
     * Loads highest unlocked tiers for all pages.
     */
    public static Map<Integer, Integer> loadAll(
            UUID uuid,
            Connection connection,
            Logger logger
    ) {

        Objects.requireNonNull(uuid, "uuid cannot be null");
        Objects.requireNonNull(connection, "connection");

        String sql = """
            SELECT page, tier FROM backpack_tiers
            WHERE uuid = ?
            """;

        Map<Integer, Integer> result = new HashMap<>();

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, uuid.toString());

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                int page = rs.getInt("page");
                int tier = rs.getInt("tier");
                if (page >= 1) {
                    result.put(page, tier);
                }
            }

        } catch (Exception e) {
            if (logger != null) {
                logger.severe(
                        "Failed to load backpack tiers for " + uuid
                );
            }
            e.printStackTrace();
        }

        return result;
    }

    /**
     * Saves highest unlocked tier for a page.
     */
    public static void save(
            UUID uuid,
            int page,
            int tier,
            Connection connection,
            Logger logger
    ) {

        Objects.requireNonNull(uuid, "uuid cannot be null");
        Objects.requireNonNull(connection, "connection");

        if (page < 1) {
            throw new IllegalArgumentException(
                    "page must be >= 1"
            );
        }

        if (tier < 0) {
            throw new IllegalArgumentException(
                    "tier must be >= 0"
            );
        }

        String sql = """
            INSERT INTO backpack_tiers (uuid, page, tier)
            VALUES (?, ?, ?)
            ON CONFLICT(uuid, page)
            DO UPDATE SET tier = excluded.tier
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, uuid.toString());
            stmt.setInt(2, page);
            stmt.setInt(3, tier);
            stmt.executeUpdate();

        } catch (Exception e) {
            if (logger != null) {
                logger.severe(
                        "Failed to save backpack tier for "
                                + uuid + ", page " + page
                );
            }
            e.printStackTrace();
        }
    }
}
