package com.minecraftcitiesnetwork.friends.core.name;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/**
 * Where Friends gets player names. Friends stores UUIDs only; every name it shows or accepts
 * comes through here. Both methods block, and are only called on Friends' database thread, so an
 * operation resolves its names and does its writes in one task.
 */
public interface PlayerNames {

    /** Every requested UUID is a key; the value is empty when no source knows the name. */
    @NotNull Map<UUID, Optional<String>> namesOf(@NotNull Collection<UUID> players);

    /** The UUID of the player who currently holds this name, ignoring case, or empty. */
    @NotNull Optional<UUID> uuidOf(@NotNull String name);
}
