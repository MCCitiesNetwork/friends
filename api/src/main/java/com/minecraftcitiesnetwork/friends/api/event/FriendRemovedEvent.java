package com.minecraftcitiesnetwork.friends.api.event;

import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * A friendship ended, for both players. Fired on the main thread after the change is committed. Not cancellable:
 * it reports what happened.
 */
public final class FriendRemovedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final UUID friend;

    public FriendRemovedEvent(@NotNull UUID player, @NotNull UUID friend) {
        this.player = player;
        this.friend = friend;
    }

    /** @return the player who ended it */
    public @NotNull UUID player() {
        return this.player;
    }

    /** @return the former friend */
    public @NotNull UUID friend() {
        return this.friend;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
