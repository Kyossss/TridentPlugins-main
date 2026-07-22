package me.mork.backpack.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

public final class BackpackPageTable {

    private BackpackPageTable() {}

    public static void init(Connection connection) {
        Objects.requireNonNull(connection, "connection");
        String sql = """
            CREATE TABLE IF NOT EXISTS backpack_pages (
                uuid TEXT NOT NULL,
                page INTEGER NOT NULL,
                unlocked INTEGER NOT NULL,
                PRIMARY KEY (uuid, page)
            )
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.execute();

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to create backpack_pages table",
                    e
            );
        }
    }

    /**
     * Loads page unlock state from database.
     * This should be used only during profile load.
     */
    public static boolean isUnlocked(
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
            SELECT unlocked FROM backpack_pages
            WHERE uuid = ? AND page = ?
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, uuid.toString());
            stmt.setInt(2, page);

            ResultSet rs = stmt.executeQuery();
            return rs.next() && rs.getInt("unlocked") == 1;

        } catch (Exception e) {
            if (logger != null) {
                logger.severe(
                        "Failed to load backpack page unlock for "
                                + uuid + ", page " + page
                );
            }
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Persists page unlock state to database.
     */
    public static void unlock(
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
            INSERT INTO backpack_pages (uuid, page, unlocked)
            VALUES (?, ?, 1)
            ON CONFLICT(uuid, page)
            DO UPDATE SET unlocked = 1
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, uuid.toString());
            stmt.setInt(2, page);
            stmt.executeUpdate();

        } catch (Exception e) {
            if (logger != null) {
                logger.severe(
                        "Failed to save backpack page unlock for "
                                + uuid + ", page " + page
                );
            }
            e.printStackTrace();
        }
    }

    /**
     * Loads all unlocked pages for a player.
     */
    public static Set<Integer> loadAllUnlocked(
            UUID uuid,
            Connection connection,
            Logger logger
    ) {

        Objects.requireNonNull(uuid, "uuid cannot be null");
        Objects.requireNonNull(connection, "connection");

        String sql = """
            SELECT page FROM backpack_pages
            WHERE uuid = ? AND unlocked = 1
            """;

        Set<Integer> pages = new HashSet<>();

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, uuid.toString());

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                int page = rs.getInt("page");
                if (page >= 1) {
                    pages.add(page);
                }
            }

        } catch (Exception e) {
            if (logger != null) {
                logger.severe(
                        "Failed to load backpack pages for " + uuid
                );
            }
            e.printStackTrace();
        }

        return pages;
    }
}
