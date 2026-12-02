package com.minecraftcitiesnetwork.friends.api.result;

import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** The outcome of sending a friend request. */
public sealed interface SendRequestResult {

    /** The request was stored. */
    record Sent(@NotNull FriendRequest request) implements SendRequestResult {
    }

    /** The sender named themselves. */
    record Self() implements SendRequestResult {
    }

    /** This player has never joined a server running Friends. */
    record NotFound(@NotNull UUID player) implements SendRequestResult {
    }

    /** The two are already friends. */
    record AlreadyFriends(@NotNull UUID target) implements SendRequestResult {
    }

    /** The sender has already sent the target a request that is still open. */
    record AlreadyRequested(@NotNull UUID target) implements SendRequestResult {
    }

    /** The target already sent the sender a request; the sender should accept it instead. */
    record TheyRequestedYou(@NotNull UUID target) implements SendRequestResult {
    }

    /** The target does not accept friend requests. */
    record TargetBlocksRequests(@NotNull UUID target) implements SendRequestResult {
    }
}
