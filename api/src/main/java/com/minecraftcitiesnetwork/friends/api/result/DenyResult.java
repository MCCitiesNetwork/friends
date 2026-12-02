package com.minecraftcitiesnetwork.friends.api.result;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** The outcome of denying a friend request. */
public sealed interface DenyResult {

    /** The request was deleted. */
    record Denied(@NotNull UUID sender) implements DenyResult {
    }

    /** There was no request from this sender. */
    record NoRequest(@NotNull UUID sender) implements DenyResult {
    }
}
