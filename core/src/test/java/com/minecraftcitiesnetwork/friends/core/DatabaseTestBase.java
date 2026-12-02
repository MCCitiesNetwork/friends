package com.minecraftcitiesnetwork.friends.core;

import com.minecraftcitiesnetwork.friends.core.settings.DatabaseSettings;
import com.minecraftcitiesnetwork.friends.core.storage.FriendsDatabase;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.testcontainers.mariadb.MariaDBContainer;

/** One MariaDB container and one migrated database for every test class; tables emptied per test. */
public abstract class DatabaseTestBase {

    private static final String ROOT_PASSWORD = "rootpass";
    private static final List<String> TABLES = List.of("FriendRequest", "Friendship", "FriendsPlayer");

    protected static final MariaDBContainer CONTAINER = new MariaDBContainer("mariadb:11.7")
            .withEnv("MARIADB_ROOT_PASSWORD", ROOT_PASSWORD);

    static {
        CONTAINER.start();
    }

    protected static FriendsDatabase database;

    protected static DatabaseSettings settings() {
        // FriendsDatabase adds the "jdbc:" prefix itself.
        return new DatabaseSettings(CONTAINER.getJdbcUrl().substring("jdbc:".length()),
                CONTAINER.getUsername(), CONTAINER.getPassword());
    }

    @BeforeAll
    static void openDatabase() throws SQLException {
        if (database == null) {
            database = FriendsDatabase.open(settings(), Logger.getLogger("test"));
        }
    }

    @BeforeEach
    void emptyTables() throws SQLException {
        try (Connection connection = DriverManager.getConnection(CONTAINER.getJdbcUrl(), "root", ROOT_PASSWORD);
             Statement statement = connection.createStatement()) {
            statement.execute("SET FOREIGN_KEY_CHECKS = 0");
            for (String table : TABLES) {
                statement.execute("TRUNCATE TABLE " + table);
            }
            statement.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }
}
