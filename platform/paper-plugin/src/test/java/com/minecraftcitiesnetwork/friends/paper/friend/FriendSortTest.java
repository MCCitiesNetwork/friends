package com.minecraftcitiesnetwork.friends.paper.friend;

import com.minecraftcitiesnetwork.friends.api.Friend;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendSortTest {

    private static final Instant T = Instant.parse("2026-11-08T12:00:00Z");

    private final Friend amy = new Friend(UUID.randomUUID(), "amy", false, T.minusSeconds(300), T.minusSeconds(10), null);
    private final Friend bob = new Friend(UUID.randomUUID(), "Bob", true, T.minusSeconds(100), T.minusSeconds(500), null);
    private final Friend cat = new Friend(UUID.randomUUID(), "cat", false, T.minusSeconds(200), null, null);
    private final Set<UUID> online = Set.of(this.cat.uuid());

    private List<String> sorted(FriendSort sort, boolean reversed) {
        List<Friend> friends = new ArrayList<>(List.of(this.amy, this.bob, this.cat));
        friends.sort(sort.comparator(this.online::contains, reversed));
        return friends.stream().map(Friend::name).toList();
    }

    @Test
    void favouritesComeFirstThenOnlineFriends() {
        Assertions.assertEquals(List.of("Bob", "cat", "amy"), sorted(FriendSort.FAVOURITES, false));
    }

    @Test
    void alphabeticalIgnoresCase() {
        Assertions.assertEquals(List.of("amy", "Bob", "cat"), sorted(FriendSort.ALPHABETICAL, false));
        Assertions.assertEquals(List.of("cat", "Bob", "amy"), sorted(FriendSort.ALPHABETICAL, true));
    }

    @Test
    void lastSeenPutsOnlineFriendsFirstThenTheMostRecent() {
        Assertions.assertEquals(List.of("cat", "amy", "Bob"), sorted(FriendSort.LAST_SEEN, false));
    }

    @Test
    void friendsSinceShowsTheLongestFriendshipFirst() {
        Assertions.assertEquals(List.of("amy", "cat", "Bob"), sorted(FriendSort.FRIENDS_SINCE, false));
    }

    @Test
    void theOrdersCycle() {
        Assertions.assertEquals(FriendSort.ALPHABETICAL, FriendSort.FAVOURITES.next());
        Assertions.assertEquals(FriendSort.FAVOURITES, FriendSort.FRIENDS_SINCE.next());
    }
}
