package com.minecraftcitiesnetwork.friends.paper.message;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.api.result.AcceptResult;
import com.minecraftcitiesnetwork.friends.api.result.DenyResult;
import com.minecraftcitiesnetwork.friends.api.result.FavouriteResult;
import com.minecraftcitiesnetwork.friends.api.result.RemoveResult;
import com.minecraftcitiesnetwork.friends.api.result.SendRequestResult;
import com.minecraftcitiesnetwork.friends.api.result.StatusResult;
import com.minecraftcitiesnetwork.friends.paper.config.ChatSettings;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendRepliesTest {

    private static final Instant NOW = Instant.parse("2026-11-08T12:00:00Z");
    private static final UUID ALEX = UUID.randomUUID();
    private static final UUID SAM = UUID.randomUUID();

    private final AtomicReference<ChatSettings> settings = new AtomicReference<>(
            new ChatSettings(new ChatSettings.JoinMessages(1, 1), new ChatSettings.Pagination(2, 2)));
    private final FriendReplies replies = new FriendReplies(TestMessages.shipped(), this.settings,
            Clock.fixed(NOW, ZoneOffset.UTC));

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static List<String> plain(List<Component> components) {
        return components.stream().map(FriendRepliesTest::plain).toList();
    }

    /** A list header: a ten-space bar, a space, the title, a space, a ten-space bar. */
    private static String header(String title) {
        return " ".repeat(11) + title + " ".repeat(11);
    }

    /** A list footer: a fifteen-space bar, then the two arrows and the bar, each after a space. */
    private static String footer(String previous, String next) {
        return " ".repeat(16) + previous + " " + next + " ".repeat(16);
    }

    private static FriendProfile profile(List<Friend> friends, List<FriendRequest> requests) {
        return new FriendProfile(ALEX, "Alex", new PlayerSettings(true, true, true), NOW, null, friends, requests);
    }

    @Test
    void everySendRequestOutcomeHasItsReply() {
        FriendRequest request = new FriendRequest(ALEX, "Alex", SAM, NOW);
        Assertions.assertEquals("Friends » You sent a friend request to Sam.",
                plain(this.replies.sent(new SendRequestResult.Sent(request), "Sam")));
        Assertions.assertEquals("Friends » You cannot do that to yourself.",
                plain(this.replies.sent(new SendRequestResult.Self(), "Alex")));
        Assertions.assertEquals("Friends » Sam has never been online.",
                plain(this.replies.sent(new SendRequestResult.NotFound(SAM), "Sam")));
        Assertions.assertEquals("Friends » You are already friends with Sam.",
                plain(this.replies.sent(new SendRequestResult.AlreadyFriends(SAM), "Sam")));
        Assertions.assertEquals("Friends » You already sent Sam a friend request.",
                plain(this.replies.sent(new SendRequestResult.AlreadyRequested(SAM), "Sam")));
        Assertions.assertEquals("Friends » Sam already sent you a friend request. [Accept] [Deny]",
                plain(this.replies.sent(new SendRequestResult.TheyRequestedYou(SAM), "Sam")));
        Assertions.assertEquals("Friends » Sam does not accept friend requests.",
                plain(this.replies.sent(new SendRequestResult.TargetBlocksRequests(SAM), "Sam")));
    }

    @Test
    void theOtherOutcomesHaveTheirReplies() {
        Assertions.assertEquals("Friends » Sam is now your friend.",
                plain(this.replies.accepted(new AcceptResult.Accepted(SAM), "Sam")));
        Assertions.assertEquals("Friends » You have no friend request from Sam.",
                plain(this.replies.accepted(new AcceptResult.NoRequest(SAM), "Sam")));
        Assertions.assertEquals("Friends » You denied Sam's friend request.",
                plain(this.replies.denied(new DenyResult.Denied(SAM), "Sam")));
        Assertions.assertEquals("Friends » You have no friend request from Sam.",
                plain(this.replies.denied(new DenyResult.NoRequest(SAM), "Sam")));
        Assertions.assertEquals("Friends » Sam is no longer your friend.",
                plain(this.replies.removed(new RemoveResult.Removed(SAM), "Sam")));
        Assertions.assertEquals("Friends » Sam is not your friend.",
                plain(this.replies.removed(new RemoveResult.NotFriends(SAM), "Sam")));
        Assertions.assertEquals("Friends » You marked Sam as a favourite.",
                plain(this.replies.favourite(new FavouriteResult.Favourited(SAM), "Sam")));
        Assertions.assertEquals("Friends » Sam is no longer a favourite.",
                plain(this.replies.favourite(new FavouriteResult.Unfavourited(SAM), "Sam")));
        Assertions.assertEquals("Friends » Sam is not your friend.",
                plain(this.replies.favourite(new FavouriteResult.NotFriends(SAM), "Sam")));
        Assertions.assertEquals("Friends » Your status is now afk.",
                plain(this.replies.status(new StatusResult.Set("afk"))));
        Assertions.assertEquals("Friends » Your status has been removed.",
                plain(this.replies.status(new StatusResult.Cleared())));
        Assertions.assertEquals("Friends » Your status is too long. At most 64 characters.",
                plain(this.replies.status(new StatusResult.TooLong(64))));
        Assertions.assertEquals("Friends » Friend requests are now blocked.",
                plain(this.replies.setting(Setting.ALLOW_REQUESTS, false)));
        Assertions.assertEquals("Friends » Join and leave messages are now on.",
                plain(this.replies.setting(Setting.NOTIFY_ON_JOIN, true)));
    }

    @Test
    void aStatusIsInsertedAsPlainText() {
        Assertions.assertEquals("Friends » Your status is now <red>hi.",
                plain(this.replies.status(new StatusResult.Set("<red>hi"))));
    }

    @Test
    void theRequestButtonsRunTheCommands() {
        Component received = this.replies.requestReceived("Sam");
        Assertions.assertEquals("Friends » Sam sent you a friend request. [Accept] [Deny]", plain(received));
        String serialized = received.toString();
        Assertions.assertTrue(serialized.contains(ClickEvent.runCommand("/friend accept Sam").toString()));
        Assertions.assertTrue(serialized.contains(ClickEvent.runCommand("/friend deny Sam").toString()));
    }

    @Test
    void favouritesComeFirstThenOnlineFriendsThenByName() {
        Friend zed = new Friend(UUID.randomUUID(), "Zed", true, NOW, NOW.minus(Duration.ofDays(2)), null);
        Friend bea = new Friend(UUID.randomUUID(), "bea", false, NOW, NOW.minus(Duration.ofHours(1)), null);
        Friend amy = new Friend(UUID.randomUUID(), "Amy", false, NOW, null, null);
        FriendProfile profile = profile(List.of(amy, bea, zed), List.of());
        Set<UUID> online = Set.of(bea.uuid());

        Assertions.assertEquals(List.of(
                header("Your friends (1/2)"),
                "[❤] Zed - offline for 2 days",
                "bea - online for 1 hour",
                footer("", "Next »")), plain(this.replies.friendList(profile, 1, online::contains)));
        Assertions.assertEquals(List.of(
                header("Your friends (2/2)"),
                "Amy - offline for hidden",
                footer("« Previous", "")), plain(this.replies.friendList(profile, 2, online::contains)));
    }

    @Test
    void aPagePastTheEndAndAnEmptyListHaveTheirReplies() {
        Friend sam = new Friend(SAM, "Sam", false, NOW, NOW, null);
        Assertions.assertEquals(List.of("Friends » There is no page 3."),
                plain(this.replies.friendList(profile(List.of(sam), List.of()), 3, uuid -> false)));
        Assertions.assertEquals(List.of("Friends » You have no friends yet. Add one with /friend add <player>."),
                plain(this.replies.friendList(profile(List.of(), List.of()), 1, uuid -> false)));
        Assertions.assertEquals(List.of("Friends » You have no open friend requests."),
                plain(this.replies.requestList(profile(List.of(), List.of()), 1)));
    }

    @Test
    void anUnknownNameIsShownAsUnknown() {
        FriendRequest request = new FriendRequest(SAM, null, ALEX, NOW);
        Assertions.assertEquals(List.of(
                header("Open requests (1/1)"),
                "- Unknown player  ",
                footer("", "")), plain(this.replies.requestList(profile(List.of(), List.of(request)), 1)));
    }
}
