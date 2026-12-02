package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.core.storage.SqlSessionWrapper;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** When the last-seen time is written: only for a session the player's friends could see. */
class PresenceRulesTest extends FriendServiceTestBase {

    private static final Instant EARLIER = NOW.minus(Duration.ofDays(2));

    /** A player who was last seen two days ago. */
    private @NotNull UUID seenEarlier(@NotNull String name) {
        UUID uuid = player(name);
        setLastSeen(uuid, EARLIER);
        return uuid;
    }

    /** The test clock never moves, so a test sets an older time to see whether it gets written again. */
    private void setLastSeen(@NotNull UUID player, @NotNull Instant lastSeen) {
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            session.playerMapper().updateLastSeen(player, lastSeen);
        }
    }

    private @NotNull Instant storedLastSeen(@NotNull UUID player) {
        return this.service.lookup(player).join().orElseThrow().lastSeen();
    }

    @Test
    void aLoadKeepsTheStoredLastSeenTime() {
        UUID alex = seenEarlier("Alex");
        Assertions.assertEquals(EARLIER, this.service.load(alex, null).join().lastSeen());
        Assertions.assertEquals(EARLIER, storedLastSeen(alex));
    }

    @Test
    void arrivingSetsTheLastSeenTimeAndRefreshesACachedFriend() {
        UUID alex = seenEarlier("Alex");
        UUID sam = player("Sam");
        this.service.sendRequest(alex, sam).join();
        this.service.accept(sam, alex).join();
        this.service.load(sam, null).join();
        this.service.load(alex, null).join();

        this.service.arrived(alex).join();

        Assertions.assertEquals(NOW, this.service.cached(alex).orElseThrow().lastSeen());
        Assertions.assertEquals(NOW, this.service.cached(sam).orElseThrow().friend(alex).orElseThrow().lastSeen());
    }

    @Test
    void anArrivalBeforeTheProfileIsLoadedLeavesNoTrace() {
        UUID alex = seenEarlier("Alex");

        this.service.arrived(alex).join();
        this.service.load(alex, null).join();
        this.service.unload(alex).join();

        Assertions.assertEquals(EARLIER, storedLastSeen(alex));
    }

    @Test
    void aHiddenPlayersArrivalLeavesNoTrace() {
        UUID staff = seenEarlier("Staff");
        this.presence.add(new HidingFilter(staff, Set.of()));
        this.service.load(staff, null).join();

        this.service.arrived(staff).join();
        Assertions.assertEquals(EARLIER, storedLastSeen(staff));

        this.service.unload(staff).join();
        Assertions.assertEquals(EARLIER, storedLastSeen(staff));
    }

    @Test
    void anUnloadAfterArrivingSetsTheLastSeenTime() {
        UUID alex = seenEarlier("Alex");
        this.service.load(alex, null).join();
        this.service.arrived(alex).join();
        setLastSeen(alex, EARLIER);

        this.service.unload(alex).join();

        Assertions.assertEquals(NOW, storedLastSeen(alex));
    }

    @Test
    void anUnloadOfASessionThatNeverArrivedKeepsTheLastSeenTime() {
        UUID alex = seenEarlier("Alex");
        this.service.load(alex, null).join();

        this.service.unload(alex).join();

        Assertions.assertEquals(EARLIER, storedLastSeen(alex));
        Assertions.assertTrue(this.service.cached(alex).isEmpty());
    }

    /** At shutdown the hiding plugin is disabled first, so its filter is gone when everyone is unloaded. */
    @Test
    void unloadingEveryoneKeepsAHiddenSessionsLastSeenTimeEvenWithoutItsFilter() {
        UUID staff = seenEarlier("Staff");
        UUID sam = seenEarlier("Sam");
        HidingFilter hiding = new HidingFilter(staff, Set.of());
        this.presence.add(hiding);
        this.service.load(staff, null).join();
        this.service.load(sam, null).join();
        this.service.arrived(staff).join();
        this.service.arrived(sam).join();
        setLastSeen(sam, EARLIER);

        this.presence.remove(hiding);
        this.service.unloadAll();

        Assertions.assertEquals(EARLIER, storedLastSeen(staff));
        Assertions.assertEquals(NOW, storedLastSeen(sam));
    }

    @Test
    void aSessionAnnouncedAsLeftIsHiddenUntilAnnouncedAsJoined() {
        UUID staff = seenEarlier("Staff");
        this.service.load(staff, null).join();
        this.service.arrived(staff).join();

        this.service.announceLeft(staff, viewer -> false).join();
        setLastSeen(staff, EARLIER);
        this.service.unload(staff).join();
        Assertions.assertEquals(EARLIER, storedLastSeen(staff));

        this.service.load(staff, null).join();
        this.service.announceJoined(staff, viewer -> false).join();
        setLastSeen(staff, EARLIER);
        this.service.unload(staff).join();
        Assertions.assertEquals(NOW, storedLastSeen(staff));
    }

    @Test
    void announcingSetsTheLastSeenTimeAndAsksForTheNotice() {
        UUID alex = seenEarlier("Alex");
        this.service.load(alex, null).join();

        this.service.announceLeft(alex, viewer -> true).join();
        Assertions.assertEquals(NOW, this.service.cached(alex).orElseThrow().lastSeen());
        this.service.announceJoined(alex, viewer -> true).join();

        Assertions.assertEquals(List.of("left " + alex, "joined " + alex), this.notices.recorded);
    }
}
