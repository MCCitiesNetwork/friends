package com.minecraftcitiesnetwork.friends.paper.player;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import com.minecraftcitiesnetwork.friends.api.PresenceFilter;
import com.minecraftcitiesnetwork.friends.core.friend.Presence;
import com.minecraftcitiesnetwork.friends.paper.config.ChatSettings;
import com.minecraftcitiesnetwork.friends.paper.message.FriendReplies;
import com.minecraftcitiesnetwork.friends.paper.message.TestMessages;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendNotifierTest {

    private static final Instant NOW = Instant.parse("2026-11-08T12:00:00Z");

    /** Records the plain text of what it was sent. */
    private static final class RecordingAudience implements Audience {
        final List<String> received = new ArrayList<>();

        @Override
        public void sendMessage(@NotNull Component message) {
            this.received.add(PlainTextComponentSerializer.plainText().serialize(message));
        }
    }

    /** Hides {@code hidden} from everyone but {@code seers}. */
    private record Hiding(@NotNull UUID hidden, @NotNull Set<UUID> seers) implements PresenceFilter {

        @Override
        public boolean isHidden(@NotNull UUID player) {
            return player.equals(this.hidden);
        }

        @Override
        public boolean canSee(@NotNull UUID viewer, @NotNull UUID target) {
            return !target.equals(this.hidden) || this.seers.contains(viewer);
        }
    }

    private final Presence presence = new Presence();
    private final Map<UUID, FriendProfile> profiles = new HashMap<>();
    private final Map<UUID, RecordingAudience> online = new HashMap<>();
    private final AtomicReference<ChatSettings> settings = new AtomicReference<>(
            new ChatSettings(new ChatSettings.JoinMessages(1, 1), new ChatSettings.Pagination(8, 8)));
    private final FriendNotifier notifier = new FriendNotifier(uuid -> Optional.ofNullable(this.profiles.get(uuid)),
            new FriendReplies(TestMessages.shipped(), this.settings, Clock.fixed(NOW, ZoneOffset.UTC)),
            this.settings, this.onlineAudience(), Visibility.of(this.onlineAudience(), this.presence));

    private static FriendProfile profile(UUID uuid, String name, boolean notify, List<UUID> friends,
                                         List<FriendRequest> requests) {
        return new FriendProfile(uuid, name, new PlayerSettings(true, notify, true), NOW, null,
                friends.stream().map(friend -> new Friend(friend, null, false, NOW, NOW, null)).toList(), requests);
    }

    /** The online players, as the plugin sees them. */
    private Function<UUID, Optional<Audience>> onlineAudience() {
        return uuid -> Optional.ofNullable(this.online.get(uuid));
    }

    private RecordingAudience goOnline(FriendProfile profile) {
        this.profiles.put(profile.uuid(), profile);
        RecordingAudience audience = new RecordingAudience();
        this.online.put(profile.uuid(), audience);
        return audience;
    }

    @Test
    void onlyOnlineFriendsWhoWantNoticesAreToldOfAJoin() {
        UUID alex = UUID.randomUUID();
        UUID sam = UUID.randomUUID();
        UUID kim = UUID.randomUUID();
        UUID lee = UUID.randomUUID();
        RecordingAudience samHears = goOnline(profile(sam, "Sam", true, List.of(alex), List.of()));
        RecordingAudience kimHears = goOnline(profile(kim, "Kim", false, List.of(alex), List.of()));
        FriendProfile alexProfile = profile(alex, "Alex", true, List.of(sam, kim, lee), List.of());
        RecordingAudience alexHears = goOnline(alexProfile);

        this.notifier.announceJoin(alexProfile);

        Assertions.assertEquals(List.of("Friends » Alex is now online."), samHears.received);
        Assertions.assertTrue(kimHears.received.isEmpty());
        Assertions.assertEquals(List.of("Friends » 2 friends are online."), alexHears.received);
    }

    @Test
    void theJoinerHearsAboutRequestsAtTheMinimum() {
        UUID alex = UUID.randomUUID();
        FriendProfile alexProfile = profile(alex, "Alex", true, List.of(),
                List.of(new FriendRequest(UUID.randomUUID(), "Sam", alex, NOW)));
        RecordingAudience alexHears = goOnline(alexProfile);

        this.notifier.announceJoin(alexProfile);

        Assertions.assertEquals(List.of("Friends » You have 1 open friend request. /friend requests"),
                alexHears.received);
    }

    @Test
    void belowTheMinimumsTheJoinerHearsNothing() {
        this.settings.set(new ChatSettings(new ChatSettings.JoinMessages(3, 2), new ChatSettings.Pagination(8, 8)));
        UUID alex = UUID.randomUUID();
        UUID sam = UUID.randomUUID();
        goOnline(profile(sam, "Sam", false, List.of(alex), List.of()));
        FriendProfile alexProfile = profile(alex, "Alex", true, List.of(sam),
                List.of(new FriendRequest(UUID.randomUUID(), "Kim", alex, NOW)));
        RecordingAudience alexHears = goOnline(alexProfile);

        this.notifier.announceJoin(alexProfile);

        Assertions.assertTrue(alexHears.received.isEmpty());
    }

    @Test
    void friendsWhoWantNoticesAreToldOfAQuit() {
        UUID alex = UUID.randomUUID();
        UUID sam = UUID.randomUUID();
        RecordingAudience samHears = goOnline(profile(sam, "Sam", true, List.of(alex), List.of()));
        // PlayerQuitEvent fires while the player is still online.
        FriendProfile alexProfile = profile(alex, "Alex", true, List.of(sam), List.of());
        goOnline(alexProfile);

        this.notifier.announceQuit(alexProfile);

        Assertions.assertEquals(List.of("Friends » Alex is now offline."), samHears.received);
    }

    @Test
    void aHiddenPlayersJoinAndQuitAreToldOnlyToFriendsWhoCanSeeThem() {
        UUID staff = UUID.randomUUID();
        UUID seer = UUID.randomUUID();
        UUID sam = UUID.randomUUID();
        RecordingAudience seerHears = goOnline(profile(seer, "Seer", true, List.of(staff), List.of()));
        RecordingAudience samHears = goOnline(profile(sam, "Sam", true, List.of(staff), List.of()));
        FriendProfile staffProfile = profile(staff, "Staff", true, List.of(seer, sam), List.of());
        goOnline(staffProfile);
        this.presence.add(new Hiding(staff, Set.of(seer)));

        this.notifier.announceJoin(staffProfile);
        this.notifier.announceQuit(staffProfile);

        Assertions.assertEquals(List.of("Friends » Staff is now online.", "Friends » Staff is now offline."),
                seerHears.received);
        Assertions.assertTrue(samHears.received.isEmpty());
    }

    @Test
    void aJoinerIsNotToldAboutAFriendHiddenFromThem() {
        UUID alex = UUID.randomUUID();
        UUID staff = UUID.randomUUID();
        UUID sam = UUID.randomUUID();
        goOnline(profile(staff, "Staff", false, List.of(alex), List.of()));
        goOnline(profile(sam, "Sam", false, List.of(alex), List.of()));
        FriendProfile alexProfile = profile(alex, "Alex", true, List.of(staff, sam), List.of());
        RecordingAudience alexHears = goOnline(alexProfile);
        this.presence.add(new Hiding(staff, Set.of()));

        this.notifier.announceJoin(alexProfile);

        Assertions.assertEquals(List.of("Friends » 1 friend is online."), alexHears.received);
    }

    @Test
    void anAnnouncedJoinOrLeaveReachesOnlyTheChosenFriends() {
        UUID staff = UUID.randomUUID();
        UUID seer = UUID.randomUUID();
        UUID sam = UUID.randomUUID();
        RecordingAudience seerHears = goOnline(profile(seer, "Seer", true, List.of(staff), List.of()));
        RecordingAudience samHears = goOnline(profile(sam, "Sam", true, List.of(staff), List.of()));
        RecordingAudience staffHears = goOnline(profile(staff, "Staff", true, List.of(seer, sam), List.of()));

        this.notifier.announce(staff, false, sam::equals);
        this.notifier.announce(staff, true, sam::equals);

        Assertions.assertEquals(List.of("Friends » Staff is now offline.", "Friends » Staff is now online."),
                samHears.received);
        Assertions.assertTrue(seerHears.received.isEmpty());
        Assertions.assertTrue(staffHears.received.isEmpty());
    }

    @Test
    void announcingAPlayerWithoutACachedProfileDoesNothing() {
        UUID sam = UUID.randomUUID();
        RecordingAudience samHears = goOnline(profile(sam, "Sam", true, List.of(), List.of()));

        this.notifier.announce(UUID.randomUUID(), true, viewer -> true);

        Assertions.assertTrue(samHears.received.isEmpty());
    }
}
