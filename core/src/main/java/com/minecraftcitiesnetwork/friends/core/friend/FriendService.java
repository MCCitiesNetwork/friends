package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.FriendsApi;
import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import com.minecraftcitiesnetwork.friends.api.PresenceFilter;
import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.api.result.AcceptResult;
import com.minecraftcitiesnetwork.friends.api.result.DenyResult;
import com.minecraftcitiesnetwork.friends.api.result.FavouriteResult;
import com.minecraftcitiesnetwork.friends.api.result.RemoveResult;
import com.minecraftcitiesnetwork.friends.api.result.SendRequestResult;
import com.minecraftcitiesnetwork.friends.api.result.StatusResult;
import com.minecraftcitiesnetwork.friends.core.name.PlayerNames;
import com.minecraftcitiesnetwork.friends.core.settings.CoreSettings;
import com.minecraftcitiesnetwork.friends.core.storage.FriendRequestEntity;
import com.minecraftcitiesnetwork.friends.core.storage.FriendRequestMapper;
import com.minecraftcitiesnetwork.friends.core.storage.FriendViewEntity;
import com.minecraftcitiesnetwork.friends.core.storage.FriendsDatabase;
import com.minecraftcitiesnetwork.friends.core.storage.FriendshipEntity;
import com.minecraftcitiesnetwork.friends.core.storage.FriendshipMapper;
import com.minecraftcitiesnetwork.friends.core.storage.PlayerEntity;
import com.minecraftcitiesnetwork.friends.core.storage.SqlSessionWrapper;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The friends rules. Every operation runs on the one database executor it is given, so each
 * operation sees the result of the one before it: two players accepting each other's requests at
 * once, or a remove racing an accept, cannot interleave.
 */
public final class FriendService implements FriendsApi {

    private final FriendsDatabase database;
    private final FriendCache cache;
    private final PlayerNames names;
    private final FriendEvents events;
    private final Presence presence;
    private final PresenceNotices notices;
    private final Executor executor;
    private final Clock clock;
    private final AtomicReference<CoreSettings> settings;
    private final Logger logger;
    private final ProfileReader reader;
    /**
     * The online players whose friends can see their session. Only these get a last-seen time when
     * they leave. Kept here, not asked of the filters at that moment: by then a filter may have
     * forgotten the player, or be gone, as at shutdown, when the hiding plugin is disabled first.
     * Database thread only, like the cache writes it follows.
     */
    private final Set<UUID> visibleSessions = new HashSet<>();

    public FriendService(@NotNull FriendsDatabase database, @NotNull FriendCache cache,
                         @NotNull PlayerNames names, @NotNull FriendEvents events, @NotNull Presence presence,
                         @NotNull PresenceNotices notices, @NotNull Executor executor, @NotNull Clock clock,
                         @NotNull AtomicReference<CoreSettings> settings, @NotNull Logger logger) {
        this.database = database;
        this.cache = cache;
        this.names = names;
        this.events = events;
        this.presence = presence;
        this.notices = notices;
        this.executor = executor;
        this.clock = clock;
        this.settings = settings;
        this.logger = logger;
        this.reader = new ProfileReader(names);
    }

    @Override
    public @NotNull Optional<FriendProfile> cached(@NotNull UUID player) {
        return this.cache.get(player);
    }

    @Override
    public @NotNull CompletableFuture<Optional<FriendProfile>> lookup(@NotNull UUID player) {
        return submit("look up " + player, () -> readProfile(player));
    }

    @Override
    public @NotNull CompletableFuture<Optional<FriendProfile>> lookup(@NotNull String name) {
        return submit("look up the player named " + name, () -> this.names.uuidOf(name).flatMap(this::readProfile));
    }

    /**
     * Caches the profile of a player who is logging in, creating their row with the default
     * settings if they are new. An existing player's last-seen time is left alone: at pre-login
     * nobody knows yet whether a presence filter will hide them, so {@link #arrived} sets it.
     *
     * @param loginName the name the player logged in with, used when no name source knows them yet:
     *                  at pre-login a new player is not in the server's user cache
     */
    public @NotNull CompletableFuture<FriendProfile> load(@NotNull UUID player, @Nullable String loginName) {
        return submit("load " + player, () -> {
            try (SqlSessionWrapper session = this.database.openSession()) {
                if (session.playerMapper().selectByUuid(player) == null) {
                    PlayerSettings defaults = this.settings.get().defaultSettings().toPlayerSettings();
                    session.playerMapper().insert(new PlayerEntity(player, defaults.allowRequests(),
                            defaults.notifyOnJoin(), defaults.showLastSeen(), now(), null));
                    session.commit();
                }
            }
            FriendProfile read = readProfile(player).orElseThrow(
                    () -> new IllegalStateException("The row just written for " + player + " is missing"));
            FriendProfile profile = read.name() != null || loginName == null ? read : read.withName(loginName);
            // Friends are refreshed by arrived, once the last-seen time they show has changed.
            this.cache.put(profile);
            return profile;
        });
    }

    /**
     * Starts the session of a player who has joined: unless a presence filter hides them, their
     * friends can see them from now, so their last-seen time is set. The filters are asked now, on
     * the calling thread, while they know whether the player is hidden; call it at join.
     */
    public @NotNull CompletableFuture<Void> arrived(@NotNull UUID player) {
        boolean hidden = this.presence.isHidden(player);
        return submit("record that " + player + " arrived", () -> {
            if (!hidden) {
                setVisible(player, true);
            }
            return null;
        });
    }

    /**
     * Records that the player left and drops their cached profile. The last-seen time is set only
     * if their friends could see the session: one that was hidden to the end leaves no trace.
     */
    public @NotNull CompletableFuture<Void> unload(@NotNull UUID player) {
        return submit("unload " + player, () -> {
            boolean seen = this.visibleSessions.remove(player);
            Optional<FriendProfile> was = this.cache.remove(player);
            // A hidden session changed nothing its friends show.
            if (seen) {
                writeLastSeen(player, now());
                refresh(was.map(FriendService::friendIdsOf).orElseGet(() -> friendIds(player)));
            }
            return null;
        });
    }

    /**
     * Records every cached player as leaving, for when the plugin shuts down: one task and one
     * session, and no refreshes, since every profile is about to be dropped anyway.
     */
    public void unloadAll() {
        submit("unload every player", () -> {
            Instant now = now();
            try (SqlSessionWrapper session = this.database.openSession()) {
                for (UUID player : this.cache.players()) {
                    if (this.visibleSessions.contains(player)) {
                        session.playerMapper().updateLastSeen(player, now);
                    }
                    this.cache.remove(player);
                }
                this.visibleSessions.clear();
                session.commit();
            }
            return null;
        });
    }

    @Override
    public @NotNull CompletableFuture<SendRequestResult> sendRequest(@NotNull UUID sender, @NotNull UUID target) {
        return submit("send a friend request from " + sender + " to " + target, () -> {
            if (sender.equals(target)) {
                return new SendRequestResult.Self();
            }
            Instant now = now();
            try (SqlSessionWrapper session = this.database.openSession()) {
                PlayerEntity targetRow = session.playerMapper().selectByUuid(target);
                if (targetRow == null) {
                    return new SendRequestResult.NotFound(target);
                }
                if (session.playerMapper().selectByUuid(sender) == null) {
                    return new SendRequestResult.NotFound(sender);
                }
                FriendRequestMapper requests = session.friendRequestMapper();
                if (session.friendshipMapper().select(sender, target) != null) {
                    return new SendRequestResult.AlreadyFriends(target);
                }
                if (requests.exists(sender, target)) {
                    return new SendRequestResult.AlreadyRequested(target);
                }
                if (requests.exists(target, sender)) {
                    return new SendRequestResult.TheyRequestedYou(target);
                }
                if (!targetRow.allowRequests()) {
                    return new SendRequestResult.TargetBlocksRequests(target);
                }
                requests.insert(new FriendRequestEntity(sender, target, now));
                session.commit();
            }
            // Profiles hold incoming requests only, so the sender's is unchanged.
            refresh(List.of(target));
            String senderName = this.cache.get(sender).map(FriendProfile::name).or(() -> nameOf(sender)).orElse(null);
            FriendRequest request = new FriendRequest(sender, senderName, target, now);
            this.events.requestSent(request);
            return new SendRequestResult.Sent(request);
        });
    }

    @Override
    public @NotNull CompletableFuture<AcceptResult> accept(@NotNull UUID accepter, @NotNull UUID sender) {
        return submit("accept the friend request from " + sender + " to " + accepter, () -> {
            Instant now = now();
            try (SqlSessionWrapper session = this.database.openSession()) {
                FriendRequestMapper requests = session.friendRequestMapper();
                if (requests.delete(sender, accepter) == 0) {
                    return new AcceptResult.NoRequest(sender);
                }
                // A reverse request is answered by the same accept.
                requests.delete(accepter, sender);
                FriendshipMapper friendships = session.friendshipMapper();
                if (friendships.select(accepter, sender) == null) {
                    friendships.insert(new FriendshipEntity(accepter, sender, false, now));
                    friendships.insert(new FriendshipEntity(sender, accepter, false, now));
                }
                session.commit();
            }
            refresh(List.of(accepter, sender));
            this.events.accepted(accepter, sender);
            return new AcceptResult.Accepted(sender);
        });
    }

    @Override
    public @NotNull CompletableFuture<DenyResult> deny(@NotNull UUID denier, @NotNull UUID sender) {
        return submit("deny the friend request from " + sender + " to " + denier, () -> {
            try (SqlSessionWrapper session = this.database.openSession()) {
                if (session.friendRequestMapper().delete(sender, denier) == 0) {
                    return new DenyResult.NoRequest(sender);
                }
                session.commit();
            }
            refresh(List.of(denier));
            this.events.denied(denier, sender);
            return new DenyResult.Denied(sender);
        });
    }

    @Override
    public @NotNull CompletableFuture<RemoveResult> remove(@NotNull UUID player, @NotNull UUID friend) {
        return submit("end the friendship of " + player + " and " + friend, () -> {
            try (SqlSessionWrapper session = this.database.openSession()) {
                FriendshipMapper friendships = session.friendshipMapper();
                if (friendships.delete(player, friend) == 0) {
                    return new RemoveResult.NotFriends(friend);
                }
                friendships.delete(friend, player);
                session.commit();
            }
            refresh(List.of(player, friend));
            this.events.removed(player, friend);
            return new RemoveResult.Removed(friend);
        });
    }

    @Override
    public @NotNull CompletableFuture<FavouriteResult> toggleFavourite(@NotNull UUID player, @NotNull UUID friend) {
        return submit("toggle " + friend + " as a favourite of " + player, () -> {
            boolean favourite;
            try (SqlSessionWrapper session = this.database.openSession()) {
                FriendshipEntity friendship = session.friendshipMapper().select(player, friend);
                if (friendship == null) {
                    return new FavouriteResult.NotFriends(friend);
                }
                favourite = !friendship.favourite();
                session.friendshipMapper().updateFavourite(player, friend, favourite);
                session.commit();
            }
            refresh(List.of(player));
            return favourite ? new FavouriteResult.Favourited(friend) : new FavouriteResult.Unfavourited(friend);
        });
    }

    @Override
    public @NotNull CompletableFuture<StatusResult> setStatus(@NotNull UUID player, @Nullable String status) {
        return submit("set the status of " + player, () -> {
            String stored = status == null || status.isBlank() ? null : status.strip();
            int maxLength = this.settings.get().statusMaxLength();
            if (stored != null && stored.length() > maxLength) {
                return new StatusResult.TooLong(maxLength);
            }
            try (SqlSessionWrapper session = this.database.openAutoCommitSession()) {
                if (session.playerMapper().updateStatus(player, stored) > 0) {
                    this.events.statusChanged(player, stored);
                }
            }
            refreshWithFriends(player);
            return stored == null ? new StatusResult.Cleared() : new StatusResult.Set(stored);
        });
    }

    @Override
    public @NotNull CompletableFuture<Void> setSetting(@NotNull UUID player, @NotNull Setting setting, boolean value) {
        return submit("change " + setting + " for " + player,
                () -> {
                    changeSetting(player, setting, current -> value);
                    return null;
                });
    }

    @Override
    public @NotNull CompletableFuture<Optional<Boolean>> toggleSetting(@NotNull UUID player, @NotNull Setting setting) {
        return submit("toggle " + setting + " for " + player, () -> changeSetting(player, setting, current -> !current));
    }

    /** Reads, changes and writes one setting in one transaction. Empty when the player has no row. */
    private @NotNull Optional<Boolean> changeSetting(@NotNull UUID player, @NotNull Setting setting,
                                                     @NotNull UnaryOperator<Boolean> change) {
        boolean value;
        try (SqlSessionWrapper session = this.database.openSession()) {
            PlayerEntity row = session.playerMapper().selectByUuid(player);
            if (row == null) {
                return Optional.empty();
            }
            value = change.apply(row.settings().get(setting));
            PlayerSettings changed = row.settings().with(setting, value);
            session.playerMapper().updateSettings(player, changed.allowRequests(), changed.notifyOnJoin(),
                    changed.showLastSeen());
            session.commit();
        }
        // Friends' profiles show only the last-seen time, not the other settings.
        if (setting == Setting.SHOW_LAST_SEEN) {
            refreshWithFriends(player);
        } else {
            refresh(List.of(player));
        }
        this.events.settingChanged(player, setting, value);
        return Optional.of(value);
    }

    @Override
    public void addPresenceFilter(@NotNull PresenceFilter filter) {
        this.presence.add(filter);
    }

    @Override
    public void removePresenceFilter(@NotNull PresenceFilter filter) {
        this.presence.remove(filter);
    }

    @Override
    public @NotNull CompletableFuture<Void> announceJoined(@NotNull UUID player, @NotNull Predicate<UUID> recipients) {
        return announce(player, true, recipients);
    }

    @Override
    public @NotNull CompletableFuture<Void> announceLeft(@NotNull UUID player, @NotNull Predicate<UUID> recipients) {
        return announce(player, false, recipients);
    }

    private @NotNull CompletableFuture<Void> announce(@NotNull UUID player, boolean joined,
                                                     @NotNull Predicate<UUID> recipients) {
        return submit("announce that " + player + (joined ? " joined" : " left"), () -> {
            if (setVisible(player, joined)) {
                this.notices.announce(player, joined, recipients);
            }
            return null;
        });
    }

    /**
     * Marks the online player's session as one their friends can see, or not, and sets their
     * last-seen time: to friends who could not see them, this is when they came or went.
     *
     * @return false, changing nothing, when the player is not online
     */
    private boolean setVisible(@NotNull UUID player, boolean visible) {
        return this.cache.get(player).map(profile -> {
            if (visible) {
                this.visibleSessions.add(player);
            } else {
                this.visibleSessions.remove(player);
            }
            Instant now = now();
            writeLastSeen(player, now);
            // The player's own profile needs only the new time; their friends' show it in their lists.
            this.cache.put(profile.withLastSeen(now));
            refresh(friendIdsOf(profile));
            return true;
        }).orElse(false);
    }

    private void writeLastSeen(@NotNull UUID player, @NotNull Instant lastSeen) {
        try (SqlSessionWrapper session = this.database.openAutoCommitSession()) {
            session.playerMapper().updateLastSeen(player, lastSeen);
        }
    }

    /** Re-reads the profile of every listed player the cache holds, after a change to them. */
    private void refresh(@NotNull Collection<UUID> players) {
        for (UUID player : players) {
            this.cache.get(player).ifPresent(known -> readProfile(player)
                    .map(read -> read.name() == null && known.name() != null ? read.withName(known.name()) : read)
                    .ifPresentOrElse(this.cache::put, () -> this.cache.remove(player)));
        }
    }

    /** Refreshes the player and their cached friends, whose profiles show the player's status and settings. */
    private void refreshWithFriends(@NotNull UUID player) {
        refresh(List.of(player));
        refresh(this.cache.get(player).map(FriendService::friendIdsOf).orElseGet(() -> friendIds(player)));
    }

    private static @NotNull List<UUID> friendIdsOf(@NotNull FriendProfile profile) {
        return profile.friends().stream().map(Friend::uuid).toList();
    }

    private @NotNull List<UUID> friendIds(@NotNull UUID player) {
        try (SqlSessionWrapper session = this.database.openAutoCommitSession()) {
            return session.friendshipMapper().selectByPlayer(player).stream()
                    .map(FriendViewEntity::friendUuid)
                    .toList();
        }
    }

    private @NotNull Optional<FriendProfile> readProfile(@NotNull UUID player) {
        try (SqlSessionWrapper session = this.database.openAutoCommitSession()) {
            return this.reader.read(session, player);
        }
    }

    private @NotNull Optional<String> nameOf(@NotNull UUID player) {
        return this.names.namesOf(List.of(player)).getOrDefault(player, Optional.empty());
    }

    /** Whole seconds: a DATETIME keeps no fractions, so a returned record equals a later read. */
    private @NotNull Instant now() {
        return this.clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }

    /** Runs the work on the database executor and logs a failure, which only a broken database causes. */
    private <T> @NotNull CompletableFuture<T> submit(@NotNull String operation, @NotNull Supplier<T> work) {
        CompletableFuture<T> future;
        try {
            future = CompletableFuture.supplyAsync(work, this.executor);
        } catch (RejectedExecutionException ex) {
            // The executor refuses work while the plugin shuts down.
            future = CompletableFuture.failedFuture(ex);
        }
        return future.whenComplete((result, failure) -> {
            if (failure != null) {
                Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                        ? failure.getCause() : failure;
                this.logger.log(Level.SEVERE, "Friends could not " + operation, cause);
            }
        });
    }
}
