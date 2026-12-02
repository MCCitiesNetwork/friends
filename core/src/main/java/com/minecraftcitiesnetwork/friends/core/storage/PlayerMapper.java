package com.minecraftcitiesnetwork.friends.core.storage;

import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Reads and writes {@code FriendsPlayer}. The SQL lives on the vendor sub-interface. */
public interface PlayerMapper {

    int insert(@NotNull PlayerEntity player);

    /** The player's row, or null when they have never joined. */
    @Nullable PlayerEntity selectByUuid(@NotNull UUID playerUuid);

    /** @return the number of rows changed: 0 means there is no such player */
    int updateLastSeen(@NotNull UUID playerUuid, @NotNull Instant lastSeen);

    /** @return the number of rows changed: 0 means there is no such player */
    int updateSettings(@NotNull UUID playerUuid, boolean allowRequests, boolean notifyOnJoin, boolean showLastSeen);

    /** @return the number of rows changed: 0 means there is no such player */
    int updateStatus(@NotNull UUID playerUuid, @Nullable String status);
}
