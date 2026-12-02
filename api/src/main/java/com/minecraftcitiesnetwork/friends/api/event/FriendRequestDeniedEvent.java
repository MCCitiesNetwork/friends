package com.minecraftcitiesnetwork.friends.api.event;

import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * A friend request was denied. Fired on the main thread after the change is committed. Not cancellable:
 * it reports what happened.
 */
public final class FriendRequestDeniedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID denier;
    private final UUID sender;

    public FriendRequestDeniedEvent(@NotNull UUID denier, @NotNull UUID sender) {
        this.denier = denier;
        this.sender = sender;
    }

    /** @return the player who denied */
    public @NotNull UUID denier() {
        return this.denier;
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
