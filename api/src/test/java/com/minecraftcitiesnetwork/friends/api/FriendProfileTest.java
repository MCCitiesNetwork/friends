package com.minecraftcitiesnetwork.friends.api;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendProfileTest {

    private static final Instant NOW = Instant.parse("2026-11-08T12:00:00Z");

    private static FriendProfile profileWith(List<Friend> friends, List<FriendRequest> requests) {
        return new FriendProfile(UUID.randomUUID(), "Alex", new PlayerSettings(true, true, true), NOW,
                null, friends, requests);
    }

    @Test
    void theProfileKeepsItsOwnCopyOfTheLists() {
        List<Friend> friends = new ArrayList<>();
        FriendProfile profile = profileWith(friends, new ArrayList<>());
        friends.add(new Friend(UUID.randomUUID(), "Sam", false, NOW, null, null));
        Assertions.assertTrue(profile.friends().isEmpty());
        Assertions.assertThrows(UnsupportedOperationException.class,
                () -> profile.friends().add(new Friend(UUID.randomUUID(), "Kim", false, NOW, null, null)));
    }

    @Test
    void aFriendIsFoundByUuid() {
        UUID sam = UUID.randomUUID();
        FriendProfile profile = profileWith(List.of(new Friend(sam, "Sam", true, NOW, null, null)), List.of());
        Assertions.assertTrue(profile.isFriendsWith(sam));
        Assertions.assertTrue(profile.friend(sam).orElseThrow().favourite());
        Assertions.assertFalse(profile.isFriendsWith(UUID.randomUUID()));
    }

    @Test
    void anIncomingRequestIsFoundBySender() {
        UUID sender = UUID.randomUUID();
        FriendProfile profile = profileWith(List.of(),
                List.of(new FriendRequest(sender, "Sam", UUID.randomUUID(), NOW)));
        Assertions.assertTrue(profile.isRequestedBy(sender));
        Assertions.assertFalse(profile.isRequestedBy(UUID.randomUUID()));
    }
}
