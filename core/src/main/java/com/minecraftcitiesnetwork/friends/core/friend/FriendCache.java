package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.NotNull;

/**
 * The profiles of online players. It holds immutable records, which the database thread
 * replaces whole after each change, so a reader on the main thread never sees half an update.
 */
public final class FriendCache {

    private final Map<UUID, FriendProfile> profiles = new ConcurrentHashMap<>();

    public @NotNull Optional<FriendProfile> get(@NotNull UUID player) {
        return Optional.ofNullable(this.profiles.get(player));
    }

    public void put(@NotNull FriendProfile profile) {
        this.profiles.put(profile.uuid(), profile);
    }

    /** Removes the profile and returns what was cached. */
    public @NotNull Optional<FriendProfile> remove(@NotNull UUID player) {
        return Optional.ofNullable(this.profiles.remove(player));
    }

    /** The players cached right now, as a copy. */
    public @NotNull Set<UUID> players() {
        return Set.copyOf(this.profiles.keySet());
    }
}
