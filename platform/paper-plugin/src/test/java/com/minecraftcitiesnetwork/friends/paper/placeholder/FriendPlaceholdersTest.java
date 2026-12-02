package com.minecraftcitiesnetwork.friends.paper.placeholder;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import com.minecraftcitiesnetwork.friends.paper.message.TestMessages;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendPlaceholdersTest {

    private static final Instant NOW = Instant.parse("2026-11-08T12:00:00Z");
    private static final UUID ALEX = UUID.randomUUID();
    private static final UUID SAM = UUID.randomUUID();
    private static final UUID KIM = UUID.randomUUID();

    private final FriendProfile alex = new FriendProfile(ALEX, "Alex", new PlayerSettings(true, false, true),
            NOW.minus(Duration.ofMinutes(5)), null,
            List.of(new Friend(SAM, "Sam", false, NOW, NOW, null), new Friend(KIM, "Kim", false, NOW, NOW, null)),
            List.of(new FriendRequest(UUID.randomUUID(), "Lee", ALEX, NOW)));
    private final Map<UUID, FriendProfile> cache = Map.of(ALEX, this.alex);
    private final FriendPlaceholders placeholders = new FriendPlaceholders(
            uuid -> Optional.ofNullable(this.cache.get(uuid)), (viewer, friend) -> viewer.equals(ALEX) && friend.equals(SAM),
            TestMessages.shipped(),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void everyParameterHasItsValue() {
        Assertions.assertEquals(Optional.of("No status"), this.placeholders.resolve(ALEX, "status"));
        Assertions.assertEquals(Optional.of("2"), this.placeholders.resolve(ALEX, "friendstotal"));
        Assertions.assertEquals(Optional.of("1"), this.placeholders.resolve(ALEX, "friendsonline"));
        Assertions.assertEquals(Optional.of("1"), this.placeholders.resolve(ALEX, "openrequests"));
        Assertions.assertEquals(Optional.of("true"), this.placeholders.resolve(ALEX, "invites"));
        Assertions.assertEquals(Optional.of("false"), this.placeholders.resolve(ALEX, "notifies"));
        Assertions.assertEquals(Optional.of("true"), this.placeholders.resolve(ALEX, "ShowLastSeen"));
        Assertions.assertEquals(Optional.of("5 minutes"), this.placeholders.resolve(ALEX, "lastseen"));
    }

    @Test
    void aPlayerWithoutACachedProfileGetsAnEmptyValue() {
        Assertions.assertEquals(Optional.of(""), this.placeholders.resolve(UUID.randomUUID(), "friendstotal"));
    }

    @Test
    void anUnknownParameterIsLeftToPlaceholderApi() {
        Assertions.assertTrue(this.placeholders.resolve(ALEX, "nonsense").isEmpty());
    }
}
