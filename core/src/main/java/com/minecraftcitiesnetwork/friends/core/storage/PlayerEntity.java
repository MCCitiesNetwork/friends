package com.minecraftcitiesnetwork.friends.core.storage;

import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A row of {@code FriendsPlayer}: a player who has joined a server running Friends. */
public record PlayerEntity(@NotNull UUID playerUuid, boolean allowRequests, boolean notifyOnJoin,
                           boolean showLastSeen, @NotNull Instant lastSeen, @Nullable String status) {

    public @NotNull PlayerSettings settings() {
        return new PlayerSettings(this.allowRequests, this.notifyOnJoin, this.showLastSeen);
    }
}
