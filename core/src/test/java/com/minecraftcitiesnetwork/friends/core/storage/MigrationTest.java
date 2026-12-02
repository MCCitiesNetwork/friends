package com.minecraftcitiesnetwork.friends.core.storage;

import com.minecraftcitiesnetwork.friends.core.DatabaseTestBase;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class MigrationTest extends DatabaseTestBase {

    private static int count(String sql) throws SQLException {
        try (Connection connection = database.dataSource().getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void theMigrationCreatesTheThreeTablesAndRecordsVersionOne() throws SQLException {
        Assertions.assertEquals(3, count("""
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = DATABASE()
                AND table_name IN ('FriendsPlayer', 'Friendship', 'FriendRequest')
                """));
        Assertions.assertEquals(1, count("SELECT MAX(version) FROM friends_schema_version"));
    }

    @Test
    void playerIdsUseTheNativeUuidType() throws SQLException {
        Assertions.assertEquals(1, count("""
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = 'FriendsPlayer'
                AND column_name = 'playerUuid' AND data_type = 'uuid'
                """));
    }

    @Test
    void openingAgainAppliesNothingTwice() throws SQLException {
        int before = count("SELECT COUNT(*) FROM friends_schema_version");
        try (FriendsDatabase second = FriendsDatabase.open(settings(), Logger.getLogger("test"))) {
            Assertions.assertEquals(before, count("SELECT COUNT(*) FROM friends_schema_version"));
        }
    }
}
