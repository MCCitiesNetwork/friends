package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.PresenceFilter;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jetbrains.annotations.NotNull;

/**
 * Who may know that a player is online, according to the filters other plugins registered.
 * Thread-safe: it is asked on the main thread and on PlaceholderAPI's threads.
 */
public final class Presence {

    private final List<PresenceFilter> filters = new CopyOnWriteArrayList<>();

    public void add(@NotNull PresenceFilter filter) {
        this.filters.add(filter);
    }

    public void remove(@NotNull PresenceFilter filter) {
        this.filters.remove(filter);
    }

    /** Whether any filter hides the player from anyone. */
    public boolean isHidden(@NotNull UUID player) {
        return this.filters.stream().anyMatch(filter -> filter.isHidden(player));
    }

    /** Whether every filter lets the viewer know that the target is online. */
    public boolean canSee(@NotNull UUID viewer, @NotNull UUID target) {
        return this.filters.stream().allMatch(filter -> filter.canSee(viewer, target));
    }
}
