package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.result.AcceptResult;
import com.minecraftcitiesnetwork.friends.api.result.DenyResult;
import com.minecraftcitiesnetwork.friends.api.result.SendRequestResult;
import com.minecraftcitiesnetwork.friends.core.storage.FriendRequestEntity;
import com.minecraftcitiesnetwork.friends.core.storage.SqlSessionWrapper;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendRequestsTest extends FriendServiceTestBase {

    @Test
    void aRequestIsStoredAndNamesItsSender() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        SendRequestResult result = this.service.sendRequest(alex, sam).join();
        Assertions.assertEquals(new SendRequestResult.Sent(new FriendRequest(alex, "Alex", sam, NOW)), result);
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            Assertions.assertTrue(session.friendRequestMapper().exists(alex, sam));
        }
    }

    @Test
    void aPlayerCannotRequestThemselves() {
        UUID alex = player("Alex");
        Assertions.assertInstanceOf(SendRequestResult.Self.class, this.service.sendRequest(alex, alex).join());
    }

    @Test
    void aTargetWhoNeverJoinedIsNotFound() {
        UUID alex = player("Alex");
        UUID stranger = UUID.randomUUID();
        Assertions.assertEquals(new SendRequestResult.NotFound(stranger), this.service.sendRequest(alex, stranger).join());
    }

    @Test
    void aSenderWhoNeverJoinedIsNotFound() {
        UUID stranger = UUID.randomUUID();
        UUID sam = player("Sam");
        Assertions.assertEquals(new SendRequestResult.NotFound(stranger), this.service.sendRequest(stranger, sam).join());
    }

    @Test
    void friendsCannotRequestEachOther() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        this.service.sendRequest(alex, sam).join();
        this.service.accept(sam, alex).join();
        Assertions.assertInstanceOf(SendRequestResult.AlreadyFriends.class, this.service.sendRequest(alex, sam).join());
    }

    @Test
    void aSecondRequestIsRefused() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        this.service.sendRequest(alex, sam).join();
        Assertions.assertInstanceOf(SendRequestResult.AlreadyRequested.class, this.service.sendRequest(alex, sam).join());
    }

    @Test
    void requestingSomeoneWhoRequestedYouDoesNotAccept() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        this.service.sendRequest(sam, alex).join();
        Assertions.assertInstanceOf(SendRequestResult.TheyRequestedYou.class, this.service.sendRequest(alex, sam).join());
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            Assertions.assertNull(session.friendshipMapper().select(alex, sam));
        }
    }

    @Test
    void aTargetWhoBlocksRequestsRefusesThem() {
        UUID alex = player("Alex");
        UUID sam = player("Sam", false, true);
        Assertions.assertInstanceOf(SendRequestResult.TargetBlocksRequests.class,
                this.service.sendRequest(alex, sam).join());
    }

    @Test
    void acceptingWritesBothFriendshipRowsAndDeletesBothRequests() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        this.service.sendRequest(alex, sam).join();
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            // A reverse request can exist when it was sent before the first one was answered.
            session.friendRequestMapper().insert(new FriendRequestEntity(sam, alex, NOW));
        }
        Assertions.assertEquals(new AcceptResult.Accepted(alex), this.service.accept(sam, alex).join());
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            Assertions.assertNotNull(session.friendshipMapper().select(alex, sam));
            Assertions.assertNotNull(session.friendshipMapper().select(sam, alex));
            Assertions.assertFalse(session.friendRequestMapper().exists(alex, sam));
            Assertions.assertFalse(session.friendRequestMapper().exists(sam, alex));
        }
    }

    @Test
    void acceptingWithoutARequestDoesNothing() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        Assertions.assertEquals(new AcceptResult.NoRequest(alex), this.service.accept(sam, alex).join());
    }

    @Test
    void denyingDeletesTheRequest() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        this.service.sendRequest(alex, sam).join();
        Assertions.assertEquals(new DenyResult.Denied(alex), this.service.deny(sam, alex).join());
        Assertions.assertEquals(new DenyResult.NoRequest(alex), this.service.deny(sam, alex).join());
    }
}
