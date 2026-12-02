package com.minecraftcitiesnetwork.friends.api.result;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** The outcome of ending a friendship. */
public sealed interface RemoveResult {

    /** The friendship was ended for both players. */
    record Removed(@NotNull UUID friend) implements RemoveResult {
    }

    /** The two were not friends. */
    record NotFriends(@NotNull UUID other) implements RemoveResult {
    }
}
