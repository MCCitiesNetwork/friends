package com.minecraftcitiesnetwork.friends.paper.action;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.FriendsApi;
import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.api.result.AcceptResult;
import com.minecraftcitiesnetwork.friends.api.result.DenyResult;
import com.minecraftcitiesnetwork.friends.api.result.RemoveResult;
import com.minecraftcitiesnetwork.friends.api.result.SendRequestResult;
import com.minecraftcitiesnetwork.friends.paper.message.FriendReplies;
import com.minecraftcitiesnetwork.friends.paper.message.MessageKeys;
import com.minecraftcitiesnetwork.friends.paper.player.Visibility;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What a player can do to their friendships, shared by {@code /friend} and the menus: calls
 * {@link FriendsApi}, then replies on the main thread and tells the other player when they are
 * online. Every returned future completes on the main thread once the replies are sent, and never
 * exceptionally: a failure has been logged by the service and the player told.
 *
 * <p>A name a method takes may be null when no name source knows it; replies then show the
 * unknown-name text.
 */
public final class FriendActions {

    private final FriendsApi friends;
    private final FriendReplies replies;
    private final Executor mainThread;
    private final Function<UUID, Optional<Audience>> onlinePlayers;
    private final Visibility visibility;

    /** A message for the other player, sent if they are online. */
    private record Notice(@NotNull UUID to, @NotNull Component text) {
    }

    /** What to say: to the acting player, and to the other one when there is a notice. */
    private record Reply(@NotNull Component toPlayer, @NotNull List<Notice> notices) {

        static @NotNull Reply only(@NotNull Component toPlayer) {
            return new Reply(toPlayer, List.of());
        }

        /** The reply, with the notice only when the operation changed something for the other player. */
        static @NotNull Reply notifying(@NotNull Component toPlayer, boolean changed, @NotNull UUID other,
                                        @NotNull Component notice) {
            return new Reply(toPlayer, changed ? List.of(new Notice(other, notice)) : List.of());
        }
    }

    /**
     * @param onlinePlayers the online player with a UUID, if they are online; only called on the main thread
     * @param visibility    who may be shown which player as online
     */
    public FriendActions(@NotNull FriendsApi friends, @NotNull FriendReplies replies, @NotNull Executor mainThread,
                         @NotNull Function<UUID, Optional<Audience>> onlinePlayers, @NotNull Visibility visibility) {
        this.friends = friends;
        this.replies = replies;
        this.mainThread = mainThread;
        this.onlinePlayers = onlinePlayers;
        this.visibility = visibility;
    }

    /** One of the operations below, applied to a player found by name. */
    @FunctionalInterface
    public interface Targeted {
        @NotNull CompletableFuture<Void> apply(@NotNull Player player, @NotNull UUID target, @Nullable String targetName);
    }

    /** The cached profile of an online player. No IO. */
    public @NotNull Optional<FriendProfile> cached(@NotNull UUID player) {
        return this.friends.cached(player);
    }

    /**
     * The friends the viewer may be shown as online, worked out once for a whole list or menu: the
     * presence filters are asked once per friend, not at every comparison of a sort. Main thread only.
     */
    public @NotNull Set<UUID> onlineFriends(@NotNull FriendProfile viewer) {
        return viewer.friends().stream()
                .map(Friend::uuid)
                .filter(friend -> this.visibility.isOnlineTo(viewer.uuid(), friend))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Finds the player with this name, refuses the player themselves, then runs {@code action}.
     * A name nobody has joined with gets the never-joined reply.
     */
    public @NotNull CompletableFuture<Void> byName(@NotNull Player player, @NotNull String typedName,
                                                   @NotNull Targeted action) {
        UUID self = player.getUniqueId();
        return this.friends.lookup(typedName).thenComposeAsync(found -> {
            if (found.isEmpty()) {
                player.sendMessage(this.replies.message(MessageKeys.COMMON_NEVER_JOINED, typedName));
                return CompletableFuture.<Void>completedFuture(null);
            }
            FriendProfile target = found.get();
            if (target.uuid().equals(self)) {
                player.sendMessage(this.replies.message(MessageKeys.COMMON_NOT_YOURSELF));
                return CompletableFuture.<Void>completedFuture(null);
            }
            return action.apply(player, target.uuid(), Objects.requireNonNullElse(target.name(), typedName));
        }, this.mainThread).exceptionallyAsync(failure -> error(player), this.mainThread);
    }

    /**
     * Runs {@code use} on the main thread with the player's profile (cached, or read when it is
     * not). A missing profile or a failed read gets the error reply instead.
     */
    public @NotNull CompletableFuture<Void> withProfile(@NotNull Player player, @NotNull Consumer<FriendProfile> use) {
        return profileOf(player.getUniqueId()).thenAcceptAsync(profile -> profile.ifPresentOrElse(use,
                        () -> player.sendMessage(this.replies.message(MessageKeys.COMMON_ERROR))), this.mainThread)
                .exceptionallyAsync(failure -> error(player), this.mainThread);
    }

    /** The cached profile, or one read from the database when none is cached. */
    public @NotNull CompletableFuture<Optional<FriendProfile>> profileOf(@NotNull UUID player) {
        Optional<FriendProfile> cached = this.friends.cached(player);
        return cached.isPresent() ? CompletableFuture.completedFuture(cached) : this.friends.lookup(player);
    }

    public @NotNull CompletableFuture<Void> sendRequest(@NotNull Player player, @NotNull UUID target,
                                                        @Nullable String targetName) {
        Component notice = this.replies.requestReceived(player.getName());
        return deliver(player, this.friends.sendRequest(player.getUniqueId(), target).thenApply(result ->
                Reply.notifying(this.replies.sent(result, targetName), result instanceof SendRequestResult.Sent,
                        target, notice)));
    }

    public @NotNull CompletableFuture<Void> accept(@NotNull Player player, @NotNull UUID sender,
                                                   @Nullable String senderName) {
        Component notice = this.replies.message(MessageKeys.ACCEPT_ACCEPTED_OTHER, player.getName());
        return deliver(player, this.friends.accept(player.getUniqueId(), sender).thenApply(result ->
                Reply.notifying(this.replies.accepted(result, senderName), result instanceof AcceptResult.Accepted,
                        sender, notice)));
    }

    public @NotNull CompletableFuture<Void> deny(@NotNull Player player, @NotNull UUID sender,
                                                 @Nullable String senderName) {
        Component notice = this.replies.message(MessageKeys.DENY_DENIED_OTHER, player.getName());
        return deliver(player, this.friends.deny(player.getUniqueId(), sender).thenApply(result ->
                Reply.notifying(this.replies.denied(result, senderName), result instanceof DenyResult.Denied,
                        sender, notice)));
    }

    public @NotNull CompletableFuture<Void> remove(@NotNull Player player, @NotNull UUID friend,
                                                   @Nullable String friendName) {
        Component notice = this.replies.message(MessageKeys.REMOVE_REMOVED_OTHER, player.getName());
        return deliver(player, this.friends.remove(player.getUniqueId(), friend).thenApply(result ->
                Reply.notifying(this.replies.removed(result, friendName), result instanceof RemoveResult.Removed,
                        friend, notice)));
    }

    public @NotNull CompletableFuture<Void> toggleFavourite(@NotNull Player player, @NotNull UUID friend,
                                                            @Nullable String friendName) {
        return deliver(player, this.friends.toggleFavourite(player.getUniqueId(), friend)
                .thenApply(result -> Reply.only(this.replies.favourite(result, friendName))));
    }

    /** Staff clearing another player's status; the player is told a staff member did it. */
    public @NotNull CompletableFuture<Void> clearStatusOf(@NotNull Player staff, @NotNull UUID target,
                                                          @Nullable String targetName) {
        return deliver(staff, this.friends.setStatus(target, null).thenApply(result -> Reply.notifying(
                this.replies.message(MessageKeys.STATUS_CLEARED_OTHER, targetName), true, target,
                this.replies.message(MessageKeys.STATUS_CLEARED_BY_STAFF))));
    }

    /** Sets the player's own status. */
    public @NotNull CompletableFuture<Void> setStatus(@NotNull Player player, @NotNull String status) {
        return deliver(player, this.friends.setStatus(player.getUniqueId(), status)
                .thenApply(result -> Reply.only(this.replies.status(result))));
    }

    /** Clears the player's own status. */
    public @NotNull CompletableFuture<Void> clearStatus(@NotNull Player player) {
        // The API takes null for "no status".
        return deliver(player, this.friends.setStatus(player.getUniqueId(), null)
                .thenApply(result -> Reply.only(this.replies.status(result))));
    }

    /** Flips one of the player's settings. */
    public @NotNull CompletableFuture<Void> toggle(@NotNull Player player, @NotNull Setting setting) {
        return deliver(player, this.friends.toggleSetting(player.getUniqueId(), setting).thenApply(value ->
                Reply.only(value.map(on -> this.replies.setting(setting, on))
                        .orElseGet(() -> this.replies.message(MessageKeys.COMMON_ERROR)))));
    }

    private @NotNull CompletableFuture<Void> deliver(@NotNull Player player, @NotNull CompletableFuture<Reply> reply) {
        return reply.thenAcceptAsync(done -> {
            player.sendMessage(done.toPlayer());
            for (Notice notice : done.notices()) {
                this.onlinePlayers.apply(notice.to()).ifPresent(other -> other.sendMessage(notice.text()));
            }
        }, this.mainThread).exceptionallyAsync(failure -> error(player), this.mainThread);
    }

    /** Main thread. The service has already logged the cause; the player only hears that it failed. */
    private @Nullable Void error(@NotNull Player player) {
        player.sendMessage(this.replies.message(MessageKeys.COMMON_ERROR));
        return null;
    }
}
