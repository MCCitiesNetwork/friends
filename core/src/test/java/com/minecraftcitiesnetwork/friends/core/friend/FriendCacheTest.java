package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendCacheTest {

    private static FriendProfile profile(UUID uuid, String status) {
        return new FriendProfile(uuid, "Alex", new PlayerSettings(true, true, true),
                Instant.parse("2026-11-08T12:00:00Z"), status, List.of(), List.of());
    }

    @Test
    void puttingAProfileReplacesTheWholeSnapshot() {
        FriendCache cache = new FriendCache();
        UUID alex = UUID.randomUUID();
        cache.put(profile(alex, "old"));
        cache.put(profile(alex, "new"));
        Assertions.assertEquals("new", cache.get(alex).orElseThrow().status());
        Assertions.assertEquals(1, cache.players().size());
    }

    @Test
    void removingReturnsWhatWasCached() {
        FriendCache cache = new FriendCache();
        UUID alex = UUID.randomUUID();
        cache.put(profile(alex, null));
        Assertions.assertTrue(cache.remove(alex).isPresent());
        Assertions.assertTrue(cache.get(alex).isEmpty());
        Assertions.assertTrue(cache.remove(alex).isEmpty());
    }
}
