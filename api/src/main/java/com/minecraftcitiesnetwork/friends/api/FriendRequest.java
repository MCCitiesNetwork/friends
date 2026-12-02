package com.minecraftcitiesnetwork.friends.api;

import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A friend request that has not been answered yet.
 *
 * @param sender     the player who sent it
 * @param senderName the sender's current name, or null when no name source knows it
 * @param target     the player it was sent to
 * @param sentAt     when it was sent
 */
public record FriendRequest(@NotNull UUID sender, @Nullable String senderName, @NotNull UUID target,
                            @NotNull Instant sentAt) {
}
