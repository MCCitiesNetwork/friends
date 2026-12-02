package com.minecraftcitiesnetwork.friends.api.event;

import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A player's status was set or cleared. Fired on the main thread after the change is committed.
 * Not cancellable: it reports what happened.
 */
public final class FriendStatusChangedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final String status;

    public FriendStatusChangedEvent(@NotNull UUID player, @Nullable String status) {
        this.player = player;
        this.status = status;
    }

    /** @return the player */
    public @NotNull UUID player() {
        return this.player;
    }

    /** @return the new status, or null when it was cleared */
    public @Nullable String status() {
        return this.status;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
