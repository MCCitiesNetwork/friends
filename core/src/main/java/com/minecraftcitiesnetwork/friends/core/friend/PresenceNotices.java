package com.minecraftcitiesnetwork.friends.core.friend;

import java.util.UUID;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;

/**
 * Sends the notices of {@code FriendsApi.announceJoined} and {@code announceLeft}. Called on the
 * database thread, after the last-seen time is saved; the Paper module sends on the main thread.
 */
@FunctionalInterface
public interface PresenceNotices {

    /**
     * Tells the online friends {@code recipients} accepts that the player joined, or left.
     *
     * @param recipients tested on the main thread
     */
    void announce(@NotNull UUID player, boolean joined, @NotNull Predicate<UUID> recipients);
}
