package com.minecraftcitiesnetwork.friends.api;

import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One friend, as seen from the player whose profile lists them.
 *
 * @param uuid      the friend
 * @param name      the friend's current name, or null when no name source knows it
 * @param favourite whether the profile's owner marked this friend as a favourite
 * @param since     when the friendship began
 * @param lastSeen  when the friend was last online, or null when they hide it
 * @param status    the friend's status message, or null when they have none
 */
public record Friend(@NotNull UUID uuid, @Nullable String name, boolean favourite, @NotNull Instant since,
                     @Nullable Instant lastSeen, @Nullable String status) {
}
