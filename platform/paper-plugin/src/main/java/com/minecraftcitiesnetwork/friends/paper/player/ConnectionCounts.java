package com.minecraftcitiesnetwork.friends.paper.player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.NotNull;

/**
 * How many connections each player has open. A player who rejoins quickly logs in again before
 * their old connection has closed, so the old connection's close must not unload the profile the
 * new login just loaded. Called from the login and connection-close threads, hence concurrent.
 */
final class ConnectionCounts {

    private final Map<UUID, Integer> open = new ConcurrentHashMap<>();

    void opened(@NotNull UUID player) {
        this.open.merge(player, 1, Integer::sum);
    }

    /** @return whether that was the player's last open connection */
    boolean closed(@NotNull UUID player) {
        Integer remaining = this.open.computeIfPresent(player, (uuid, count) -> count > 1 ? count - 1 : null);
        return remaining == null;
    }
}
