package com.minecraftcitiesnetwork.friends.core.storage;

import com.minecraftcitiesnetwork.friends.core.DatabaseTestBase;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class MapperTest extends DatabaseTestBase {

    private static final Instant T1 = Instant.parse("2026-11-08T12:00:00Z");
    private static final Instant T2 = Instant.parse("2026-11-08T13:00:00Z");

    private static UUID insertPlayer(SqlSessionWrapper session, boolean showLastSeen, String status) {
        UUID uuid = UUID.randomUUID();
        session.playerMapper().insert(new PlayerEntity(uuid, true, true, showLastSeen, T1, status));
        return uuid;
    }

    @Test
    void aPlayerRowReadsBackAsWritten() {
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            UUID uuid = insertPlayer(session, false, "afk");
            Assertions.assertEquals(new PlayerEntity(uuid, true, true, false, T1, "afk"),
                    session.playerMapper().selectByUuid(uuid));
            Assertions.assertNull(session.playerMapper().selectByUuid(UUID.randomUUID()));
        }
    }

    @Test
    void playerUpdatesChangeOnlyTheirColumns() {
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            UUID uuid = insertPlayer(session, true, null);
            PlayerMapper players = session.playerMapper();
            Assertions.assertEquals(1, players.updateLastSeen(uuid, T2));
            Assertions.assertEquals(1, players.updateSettings(uuid, false, true, false));
            Assertions.assertEquals(1, players.updateStatus(uuid, "busy"));
            Assertions.assertEquals(new PlayerEntity(uuid, false, true, false, T2, "busy"), players.selectByUuid(uuid));
            Assertions.assertEquals(1, players.updateStatus(uuid, null));
            Assertions.assertNull(players.selectByUuid(uuid).status());
        }
    }

    @Test
    void aFriendsListJoinsTheFriendsRowOldestFirst() {
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            UUID alex = insertPlayer(session, true, null);
            UUID sam = insertPlayer(session, false, "afk");
            UUID kim = insertPlayer(session, true, null);
            FriendshipMapper friendships = session.friendshipMapper();
            friendships.insert(new FriendshipEntity(alex, kim, false, T2));
            friendships.insert(new FriendshipEntity(alex, sam, true, T1));
            Assertions.assertEquals(List.of(
                    new FriendViewEntity(sam, true, T1, T1, false, "afk"),
                    new FriendViewEntity(kim, false, T2, T1, true, null)), friendships.selectByPlayer(alex));
            Assertions.assertEquals(new FriendshipEntity(alex, sam, true, T1), friendships.select(alex, sam));
            Assertions.assertNull(friendships.select(sam, alex));
        }
    }

    @Test
    void favouriteAndDeleteReportTheRowsTheyTouched() {
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            UUID alex = insertPlayer(session, true, null);
            UUID sam = insertPlayer(session, true, null);
            FriendshipMapper friendships = session.friendshipMapper();
            friendships.insert(new FriendshipEntity(alex, sam, false, T1));
            Assertions.assertEquals(1, friendships.updateFavourite(alex, sam, true));
            Assertions.assertTrue(friendships.select(alex, sam).favourite());
            Assertions.assertEquals(1, friendships.delete(alex, sam));
            Assertions.assertEquals(0, friendships.delete(alex, sam));
        }
    }

    @Test
    void requestsAreFoundByTargetAndDeletedOnce() {
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            UUID alex = insertPlayer(session, true, null);
            UUID sam = insertPlayer(session, true, null);
            FriendRequestMapper requests = session.friendRequestMapper();
            requests.insert(new FriendRequestEntity(sam, alex, T1));
            Assertions.assertTrue(requests.exists(sam, alex));
            Assertions.assertFalse(requests.exists(alex, sam));
            Assertions.assertEquals(List.of(new FriendRequestEntity(sam, alex, T1)), requests.selectByTarget(alex));
            Assertions.assertEquals(1, requests.delete(sam, alex));
            Assertions.assertEquals(0, requests.delete(sam, alex));
        }
    }

    @Test
    void removingAPlayerRemovesTheirFriendshipsAndRequests() throws SQLException {
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            UUID alex = insertPlayer(session, true, null);
            UUID sam = insertPlayer(session, true, null);
            session.friendshipMapper().insert(new FriendshipEntity(alex, sam, false, T1));
            session.friendRequestMapper().insert(new FriendRequestEntity(sam, alex, T1));
            try (Connection connection = database.dataSource().getConnection();
                 PreparedStatement delete = connection.prepareStatement(
                         "DELETE FROM FriendsPlayer WHERE playerUuid = ?")) {
                delete.setString(1, sam.toString());
                delete.executeUpdate();
            }
            Assertions.assertTrue(session.friendshipMapper().selectByPlayer(alex).isEmpty());
            Assertions.assertTrue(session.friendRequestMapper().selectByTarget(alex).isEmpty());
        }
    }
}
