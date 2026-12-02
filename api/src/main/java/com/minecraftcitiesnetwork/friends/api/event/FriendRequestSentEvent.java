package com.minecraftcitiesnetwork.friends.api.event;

import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * A friend request was stored. Fired on the main thread after the change is committed. Not cancellable:
 * it reports what happened.
 */
public final class FriendRequestSentEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final FriendRequest request;

    public FriendRequestSentEvent(@NotNull FriendRequest request) {
        this.request = request;
    }

    /** @return the request */
    public @NotNull FriendRequest request() {
        return this.request;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
