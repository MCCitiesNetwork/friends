package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.core.settings.CoreSettings;
import com.minecraftcitiesnetwork.friends.core.settings.DefaultPlayerSettings;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ProfileLoadingTest extends FriendServiceTestBase {

    @Test
    void aNewPlayerGetsTheDefaultSettingsAndIsCached() {
        this.settings.set(new CoreSettings(new DefaultPlayerSettings(false, true, false), 64));
        UUID newcomer = UUID.randomUUID();
        this.names.with(newcomer, "Newcomer");
        FriendProfile profile = this.service.load(newcomer, "Newcomer").join();
        Assertions.assertEquals(new PlayerSettings(false, true, false), profile.settings());
        Assertions.assertEquals(NOW, profile.lastSeen());
        Assertions.assertEquals("Newcomer", profile.name());
        Assertions.assertEquals(profile, this.service.cached(newcomer).orElseThrow());
    }

    @Test
    void theLoginNameIsUsedWhenNoNameSourceKnowsThePlayerYet() {
        UUID newcomer = UUID.randomUUID();
        Assertions.assertEquals("Newcomer", this.service.load(newcomer, "Newcomer").join().name());
        Assertions.assertEquals("Newcomer", this.service.cached(newcomer).orElseThrow().name());
    }

    @Test
    void unloadingEvictsTheProfile() {
        UUID alex = player("Alex");
        this.service.load(alex, null).join();
        this.service.unload(alex).join();
        Assertions.assertTrue(this.service.cached(alex).isEmpty());
    }

    @Test
    void anAcceptRefreshesBothCachedProfiles() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        this.service.load(alex, null).join();
        this.service.load(sam, null).join();
        this.service.sendRequest(alex, sam).join();
        Assertions.assertTrue(this.service.cached(sam).orElseThrow().isRequestedBy(alex));
        this.service.accept(sam, alex).join();
        Assertions.assertTrue(this.service.cached(alex).orElseThrow().isFriendsWith(sam));
        Assertions.assertTrue(this.service.cached(sam).orElseThrow().isFriendsWith(alex));
        Assertions.assertFalse(this.service.cached(sam).orElseThrow().isRequestedBy(alex));
    }

    @Test
    void aStatusChangeRefreshesACachedFriend() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        this.service.sendRequest(alex, sam).join();
        this.service.accept(sam, alex).join();
        this.service.load(sam, null).join();
        this.service.setStatus(alex, "afk").join();
        Assertions.assertEquals("afk", this.service.cached(sam).orElseThrow().friend(alex).orElseThrow().status());
    }

    @Test
    void hidingLastSeenHidesItFromACachedFriend() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        this.service.sendRequest(alex, sam).join();
        this.service.accept(sam, alex).join();
        this.service.load(sam, null).join();
        Assertions.assertNotNull(this.service.cached(sam).orElseThrow().friend(alex).orElseThrow().lastSeen());
        this.service.setSetting(alex, Setting.SHOW_LAST_SEEN, false).join();
        Assertions.assertNull(this.service.cached(sam).orElseThrow().friend(alex).orElseThrow().lastSeen());
    }

    @Test
    void aLookupByNameFindsThePlayer() {
        UUID alex = player("Alex");
        Assertions.assertEquals(alex, this.service.lookup("aLeX").join().orElseThrow().uuid());
        Assertions.assertTrue(this.service.lookup("Nobody").join().isEmpty());
    }

    @Test
    void aKnownNameOfAPlayerWhoNeverJoinedFindsNothing() {
        this.names.with(UUID.randomUUID(), "Ghost");
        Assertions.assertTrue(this.service.lookup("Ghost").join().isEmpty());
    }
}
