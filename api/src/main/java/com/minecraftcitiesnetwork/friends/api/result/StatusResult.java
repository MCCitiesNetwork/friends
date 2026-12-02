package com.minecraftcitiesnetwork.friends.api.result;

import org.jetbrains.annotations.NotNull;

/** The outcome of setting a status message. */
public sealed interface StatusResult {

    /** The status was stored, with surrounding spaces removed. */
    record Set(@NotNull String status) implements StatusResult {
    }

    /** The status was removed. */
    record Cleared() implements StatusResult {
    }

    /** The status is longer than the server allows. */
    record TooLong(int maxLength) implements StatusResult {
    }
}
