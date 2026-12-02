package com.minecraftcitiesnetwork.friends.core.storage;

import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** One friendship joined to the friend's {@code FriendsPlayer} row, as a friends list shows it. */
public record FriendViewEntity(@NotNull UUID friendUuid, boolean favourite, @NotNull Instant createdTime,
                               @NotNull Instant lastSeen, boolean showLastSeen, @Nullable String status) {
}
