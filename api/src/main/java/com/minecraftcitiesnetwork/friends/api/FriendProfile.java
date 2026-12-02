package com.minecraftcitiesnetwork.friends.api;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Everything Friends knows about one player, at one moment. Profiles are immutable: a change
 * produces a new profile.
 *
 * @param uuid             the player
 * @param name             the player's current name, or null when no name source knows it
 * @param settings         the player's settings
 * @param lastSeen         when the player was last online
 * @param status           the player's status message, or null when they have none
 * @param friends          the player's friends, oldest friendship first
 * @param incomingRequests requests sent to the player and not yet answered, oldest first
 */
public record FriendProfile(@NotNull UUID uuid, @Nullable String name, @NotNull PlayerSettings settings,
                            @NotNull Instant lastSeen, @Nullable String status, @NotNull List<Friend> friends,
                            @NotNull List<FriendRequest> incomingRequests) {

    public FriendProfile {
        friends = List.copyOf(friends);
        incomingRequests = List.copyOf(incomingRequests);
    }

    /** A copy with the player's name set. */
    public @NotNull FriendProfile withName(@NotNull String name) {
        return new FriendProfile(this.uuid, name, this.settings, this.lastSeen, this.status, this.friends,
                this.incomingRequests);
    }

    public @NotNull FriendProfile withLastSeen(@NotNull Instant lastSeen) {
        return new FriendProfile(this.uuid, this.name, this.settings, lastSeen, this.status, this.friends,
                this.incomingRequests);
    }

    /** The friend with this UUID, if the player is friends with them. */
    public @NotNull Optional<Friend> friend(@NotNull UUID uuid) {
        return this.friends.stream().filter(friend -> friend.uuid().equals(uuid)).findFirst();
    }

    public boolean isFriendsWith(@NotNull UUID uuid) {
        return this.friend(uuid).isPresent();
    }

    /** Whether this player has an unanswered request from {@code uuid}. */
    public boolean isRequestedBy(@NotNull UUID uuid) {
        return this.incomingRequests.stream().anyMatch(request -> request.sender().equals(uuid));
    }
}
