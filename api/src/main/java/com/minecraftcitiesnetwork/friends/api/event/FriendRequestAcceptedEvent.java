package com.minecraftcitiesnetwork.friends.api.event;

import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * A friend request was accepted: the two players are now friends. Fired on the main thread after the change is committed. Not cancellable:
 * it reports what happened.
 */
public final class FriendRequestAcceptedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID accepter;
    private final UUID sender;

    public FriendRequestAcceptedEvent(@NotNull UUID accepter, @NotNull UUID sender) {
        this.accepter = accepter;
        this.sender = sender;
    }

    /** @return the player who accepted */
    public @NotNull UUID accepter() {
        return this.accepter;
    }

    /** @return the player who sent the request */
    public @NotNull UUID sender() {
        return this.sender;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
