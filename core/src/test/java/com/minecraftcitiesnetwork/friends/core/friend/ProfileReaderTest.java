package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.core.DatabaseTestBase;
import com.minecraftcitiesnetwork.friends.core.name.FakePlayerNames;
import com.minecraftcitiesnetwork.friends.core.storage.FriendRequestEntity;
import com.minecraftcitiesnetwork.friends.core.storage.FriendshipEntity;
import com.minecraftcitiesnetwork.friends.core.storage.PlayerEntity;
import com.minecraftcitiesnetwork.friends.core.storage.SqlSessionWrapper;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ProfileReaderTest extends DatabaseTestBase {

    private static final Instant T1 = Instant.parse("2026-11-08T12:00:00Z");

    @Test
    void aProfileHasItsFriendsAndRequestsNamedInOneLookup() {
        UUID alex = UUID.randomUUID();
        UUID sam = UUID.randomUUID();
        UUID kim = UUID.randomUUID();
        FakePlayerNames names = new FakePlayerNames().with(alex, "Alex").with(sam, "Sam");
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            session.playerMapper().insert(new PlayerEntity(alex, true, true, true, T1, null));
            session.playerMapper().insert(new PlayerEntity(sam, true, true, false, T1, "afk"));
            session.playerMapper().insert(new PlayerEntity(kim, true, true, true, T1, null));
            session.friendshipMapper().insert(new FriendshipEntity(alex, sam, true, T1));
            session.friendRequestMapper().insert(new FriendRequestEntity(kim, alex, T1));

            FriendProfile profile = new ProfileReader(names).read(session, alex).orElseThrow();

            Assertions.assertEquals(1, names.namesOfCalls());
            Assertions.assertEquals("Alex", profile.name());
            Friend friend = profile.friends().getFirst();
            Assertions.assertEquals("Sam", friend.name());
            Assertions.assertEquals("afk", friend.status());
            Assertions.assertNull(friend.lastSeen(), "Sam hides their last-seen time");
            Assertions.assertNull(profile.incomingRequests().getFirst().senderName(), "no source knows Kim");
            Assertions.assertEquals(kim, profile.incomingRequests().getFirst().sender());
        }
    }

    @Test
    void aPlayerWithoutARowHasNoProfile() {
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            Assertions.assertTrue(new ProfileReader(new FakePlayerNames()).read(session, UUID.randomUUID()).isEmpty());
        }
    }
}
