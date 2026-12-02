package com.minecraftcitiesnetwork.friends.core.storage;

import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** A row of {@code FriendRequest}: an unanswered request from sender to target. */
public record FriendRequestEntity(@NotNull UUID senderUuid, @NotNull UUID targetUuid,
                                  @NotNull Instant createdTime) {
}
