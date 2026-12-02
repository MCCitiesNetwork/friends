package com.minecraftcitiesnetwork.friends.paper.action;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.FriendsApi;
import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.paper.config.ChatSettings;
import com.minecraftcitiesnetwork.friends.paper.message.FriendReplies;
import com.minecraftcitiesnetwork.friends.paper.message.TestMessages;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendActionsTest {

    private final Queue<Runnable> mainThread = new ArrayDeque<>();
    /** The players every viewer may be shown as online. */
    private final Set<UUID> visible = new HashSet<>();
    private final CompletableFuture<Object> apiResult = new CompletableFuture<>();
    private final List<String> received = new ArrayList<>();
    private final FriendActions actions = new FriendActions(api(this.apiResult),
            new FriendReplies(TestMessages.shipped(), new AtomicReference<>(new ChatSettings(
                    new ChatSettings.JoinMessages(1, 1), new ChatSettings.Pagination(8, 8))),
                    Clock.fixed(Instant.parse("2026-11-08T12:00:00Z"), ZoneOffset.UTC)),
            this.mainThread::add, uuid -> Optional.empty(), (viewer, target) -> this.visible.contains(target));

    /** An API whose every operation returns {@code result}. */
    private static @NotNull FriendsApi api(@NotNull CompletableFuture<Object> result) {
        return (FriendsApi) Proxy.newProxyInstance(FriendsApi.class.getClassLoader(),
                new Class<?>[] {FriendsApi.class}, (proxy, method, args) -> result);
    }

    /** A player who only has a UUID and records the plain text of what they are sent. */
    private @NotNull Player player() {
        UUID uuid = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "sendMessage" -> {
                        this.received.add(PlainTextComponentSerializer.plainText().serialize((Component) args[0]));
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    @Test
    void aFailedOperationStillCompletesOnTheMainThreadAfterTellingThePlayer() {
        CompletableFuture<Void> done = this.actions.toggle(player(), Setting.ALLOW_REQUESTS);

        // Failed here, as the database thread fails it.
        this.apiResult.completeExceptionally(new IllegalStateException("database down"));
        Assertions.assertFalse(done.isDone());

        this.mainThread.poll().run();
        Assertions.assertTrue(done.isDone());
        Assertions.assertFalse(done.isCompletedExceptionally());
        Assertions.assertEquals(1, this.received.size());
    }

    @Test
    void onlineFriendsKeepsOnlyTheFriendsTheViewerMaySee() {
        UUID alex = UUID.randomUUID();
        UUID sam = UUID.randomUUID();
        UUID kim = UUID.randomUUID();
        Instant now = Instant.parse("2026-11-08T12:00:00Z");
        FriendProfile profile = new FriendProfile(alex, "Alex", new PlayerSettings(true, true, true), now, null,
                List.of(new Friend(sam, "Sam", false, now, now, null), new Friend(kim, "Kim", false, now, now, null)),
                List.of());
        this.visible.add(sam);

        Assertions.assertEquals(Set.of(sam), this.actions.onlineFriends(profile));
    }
}
