package com.minecraftcitiesnetwork.friends.paper.player;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.minecraftcitiesnetwork.friends.core.friend.FriendService;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.NotNull;

/** Keeps a profile cached for every connected player. */
public final class PlayerConnectionListener implements Listener {

    private static final long LOAD_TIMEOUT_SECONDS = 10;

    private final FriendService service;
    private final Logger logger;
    private final ConnectionCounts connections = new ConnectionCounts();

    public PlayerConnectionListener(@NotNull FriendService service, @NotNull Logger logger) {
        this.service = service;
        this.logger = logger;
    }

    /**
     * Loads the profile before the player is in, so it is ready when they join. Runs last, so a
     * ban or whitelist plugin has already decided, and a refused player is never loaded. A failure
     * lets the player in anyway: refusing entry would make a database outage lock everyone out.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(@NotNull AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID player = event.getUniqueId();
        this.connections.opened(player);
        try {
            this.service.load(player, event.getName()).get(LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (TimeoutException | ExecutionException ex) {
            this.logger.log(Level.WARNING, "Could not load friends for " + player + "; retrying when they join", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Retries a load that failed at pre-login, then starts the player's session. Not earlier than
     * this priority: {@code arrived} asks the presence filters, which may only learn that the player
     * is hidden while they join.
     */
    @EventHandler
    public void onJoin(@NotNull PlayerJoinEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        if (this.service.cached(player).isEmpty()) {
            // The service logs a failure itself.
            this.service.load(player, event.getPlayer().getName());
        }
        this.service.arrived(player);
    }

    /**
     * Fires for every connection that passed pre-login, including one refused later in the login,
     * so no profile outlives its connection. Only the last open connection unloads: after a quick
     * rejoin the old connection closes after the new login has loaded the profile.
     */
    @EventHandler
    public void onConnectionClose(@NotNull PlayerConnectionCloseEvent event) {
        UUID player = event.getPlayerUniqueId();
        if (this.connections.closed(player)) {
            this.service.unload(player);
        }
    }
}
