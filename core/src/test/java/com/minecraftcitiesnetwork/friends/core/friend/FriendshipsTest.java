package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.api.result.FavouriteResult;
import com.minecraftcitiesnetwork.friends.api.result.RemoveResult;
import com.minecraftcitiesnetwork.friends.api.result.StatusResult;
import com.minecraftcitiesnetwork.friends.core.settings.CoreSettings;
import com.minecraftcitiesnetwork.friends.core.settings.DefaultPlayerSettings;
import com.minecraftcitiesnetwork.friends.core.storage.PlayerEntity;
import com.minecraftcitiesnetwork.friends.core.storage.SqlSessionWrapper;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendshipsTest extends FriendServiceTestBase {

    private void befriend(UUID a, UUID b) {
        this.service.sendRequest(a, b).join();
        this.service.accept(b, a).join();
    }

    private PlayerEntity row(UUID player) {
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            return session.playerMapper().selectByUuid(player);
        }
    }

    @Test
    void removingDeletesBothDirections() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        befriend(alex, sam);
        Assertions.assertEquals(new RemoveResult.Removed(sam), this.service.remove(alex, sam).join());
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            Assertions.assertNull(session.friendshipMapper().select(alex, sam));
            Assertions.assertNull(session.friendshipMapper().select(sam, alex));
        }
        Assertions.assertEquals(new RemoveResult.NotFriends(sam), this.service.remove(alex, sam).join());
    }

    @Test
    void favouritingIsOneSidedAndToggles() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        befriend(alex, sam);
        Assertions.assertEquals(new FavouriteResult.Favourited(sam), this.service.toggleFavourite(alex, sam).join());
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            Assertions.assertTrue(session.friendshipMapper().select(alex, sam).favourite());
            Assertions.assertFalse(session.friendshipMapper().select(sam, alex).favourite());
        }
        Assertions.assertEquals(new FavouriteResult.Unfavourited(sam), this.service.toggleFavourite(alex, sam).join());
    }

    @Test
    void onlyAFriendCanBeFavourited() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        Assertions.assertEquals(new FavouriteResult.NotFriends(sam), this.service.toggleFavourite(alex, sam).join());
    }

    @Test
    void aStatusIsTrimmedAndStored() {
        UUID alex = player("Alex");
        Assertions.assertEquals(new StatusResult.Set("afk"), this.service.setStatus(alex, "  afk ").join());
        Assertions.assertEquals("afk", row(alex).status());
    }

    @Test
    void aBlankStatusClearsIt() {
        UUID alex = player("Alex");
        this.service.setStatus(alex, "afk").join();
        Assertions.assertInstanceOf(StatusResult.Cleared.class, this.service.setStatus(alex, "   ").join());
        Assertions.assertNull(row(alex).status());
    }

    @Test
    void aStatusOverTheLimitIsRefused() {
        UUID alex = player("Alex");
        this.settings.set(new CoreSettings(new DefaultPlayerSettings(true, true, true), 5));
        Assertions.assertEquals(new StatusResult.TooLong(5), this.service.setStatus(alex, "sixsix").join());
        Assertions.assertNull(row(alex).status());
    }

    @Test
    void toggleTwiceFlipsASettingAndBackAndReportsEachValue() {
        UUID alex = player("Alex");
        Assertions.assertEquals(Optional.of(false), this.service.toggleSetting(alex, Setting.ALLOW_REQUESTS).join());
        Assertions.assertFalse(row(alex).allowRequests());
        Assertions.assertEquals(Optional.of(true), this.service.toggleSetting(alex, Setting.ALLOW_REQUESTS).join());
        Assertions.assertTrue(row(alex).allowRequests());
    }

    @Test
    void togglingForAPlayerWhoNeverJoinedChangesNothing() {
        Assertions.assertTrue(this.service.toggleSetting(UUID.randomUUID(), Setting.SHOW_LAST_SEEN).join().isEmpty());
    }

    @Test
    void aSettingChangesOnlyItsColumn() {
        UUID alex = player("Alex");
        this.service.setSetting(alex, Setting.SHOW_LAST_SEEN, false).join();
        PlayerEntity row = row(alex);
        Assertions.assertTrue(row.allowRequests());
        Assertions.assertTrue(row.notifyOnJoin());
        Assertions.assertFalse(row.showLastSeen());
    }
}
