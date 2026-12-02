package com.minecraftcitiesnetwork.friends.api.result;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** The outcome of toggling whether a friend is a favourite. Only the toggling player's side changes. */
public sealed interface FavouriteResult {

    /** The friend is now a favourite. */
    record Favourited(@NotNull UUID friend) implements FavouriteResult {
    }

    /** The friend is no longer a favourite. */
    record Unfavourited(@NotNull UUID friend) implements FavouriteResult {
    }

    /** The two are not friends. */
    record NotFriends(@NotNull UUID other) implements FavouriteResult {
    }
}
