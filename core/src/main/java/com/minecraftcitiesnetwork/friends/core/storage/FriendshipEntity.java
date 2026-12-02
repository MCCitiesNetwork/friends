package com.minecraftcitiesnetwork.friends.core.storage;

import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** A row of {@code Friendship}: one direction of a friendship. Every friendship has two. */
public record FriendshipEntity(@NotNull UUID playerUuid, @NotNull UUID friendUuid, boolean favourite,
                               @NotNull Instant createdTime) {
}
