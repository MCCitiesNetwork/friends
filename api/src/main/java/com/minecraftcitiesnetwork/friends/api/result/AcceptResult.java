package com.minecraftcitiesnetwork.friends.api.result;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** The outcome of accepting a friend request. */
public sealed interface AcceptResult {

    /** The two players are now friends. */
    record Accepted(@NotNull UUID friend) implements AcceptResult {
    }

    /** There was no request from this sender. */
    record NoRequest(@NotNull UUID sender) implements AcceptResult {
    }
}
