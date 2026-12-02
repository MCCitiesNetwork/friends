package com.minecraftcitiesnetwork.friends.api;

import com.minecraftcitiesnetwork.friends.api.result.AcceptResult;
import com.minecraftcitiesnetwork.friends.api.result.DenyResult;
import com.minecraftcitiesnetwork.friends.api.result.FavouriteResult;
import com.minecraftcitiesnetwork.friends.api.result.RemoveResult;
import com.minecraftcitiesnetwork.friends.api.result.SendRequestResult;
import com.minecraftcitiesnetwork.friends.api.result.StatusResult;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Reads and changes friendships. Fetch it with
 * {@code getServer().getServicesManager().load(FriendsApi.class)}.
 *
 * <p>Every method that returns a future does its work on Friends' database thread, one call after
 * another, and completes there, never on the server's main thread: hop back to the main thread
 * before touching Bukkit. A future completes exceptionally only when the database fails; every
 * outcome a player can cause is a case of the returned result type.
 */
public interface FriendsApi {

    /** The cached profile of an online player. No IO, safe on the main thread. */
    @NotNull Optional<FriendProfile> cached(@NotNull UUID player);

    /** The player's profile, read from the database. Empty when they have never joined a server running Friends. */
    @NotNull CompletableFuture<Optional<FriendProfile>> lookup(@NotNull UUID player);

    /**
     * The profile of the player who currently holds this name, ignoring case. Empty when no name
     * source knows the name, or when that player has never joined a server running Friends.
     */
    @NotNull CompletableFuture<Optional<FriendProfile>> lookup(@NotNull String name);

    /** Sends a friend request from {@code sender} to {@code target}. */
    @NotNull CompletableFuture<SendRequestResult> sendRequest(@NotNull UUID sender, @NotNull UUID target);

    /** Accepts the request {@code sender} sent to {@code accepter}, making them friends. */
    @NotNull CompletableFuture<AcceptResult> accept(@NotNull UUID accepter, @NotNull UUID sender);

    /** Deletes the request {@code sender} sent to {@code denier}. */
    @NotNull CompletableFuture<DenyResult> deny(@NotNull UUID denier, @NotNull UUID sender);

    /** Ends the friendship for both players. */
    @NotNull CompletableFuture<RemoveResult> remove(@NotNull UUID player, @NotNull UUID friend);

    /** Marks or unmarks {@code friend} as one of {@code player}'s favourites. */
    @NotNull CompletableFuture<FavouriteResult> toggleFavourite(@NotNull UUID player, @NotNull UUID friend);

    /**
     * Sets the player's status message; null or blank clears it. A player who has never joined
     * a server running Friends is left unchanged.
     */
    @NotNull CompletableFuture<StatusResult> setStatus(@NotNull UUID player, @Nullable String status);

    /** Changes one of the player's settings. A player who has never joined is left unchanged. */
    @NotNull CompletableFuture<Void> setSetting(@NotNull UUID player, @NotNull Setting setting, boolean value);

    /**
     * Flips one of the player's settings in one step, so two quick toggles cannot both read the
     * old value. Completes with the new value, or empty when the player has never joined.
     */
    @NotNull CompletableFuture<Optional<Boolean>> toggleSetting(@NotNull UUID player, @NotNull Setting setting);

    /** Registers a filter that hides online players from some of their friends. Any thread. */
    void addPresenceFilter(@NotNull PresenceFilter filter);

    /** Removes a filter added before; one never added is ignored. Any thread. */
    void removePresenceFilter(@NotNull PresenceFilter filter);

    /**
     * Treats the player as having just joined, for when a filter stops hiding them: their session
     * counts as visible from now and their last-seen time is set to now, then each online friend
     * {@code recipients} accepts and who wants notices gets the "is now online" notice. Does nothing
     * for a player who is not online.
     *
     * @param recipients tested on the main thread; pass {@code viewer -> false} to send no notice
     */
    @NotNull CompletableFuture<Void> announceJoined(@NotNull UUID player, @NotNull Predicate<UUID> recipients);

    /**
     * Treats the player as having just left, for when a filter starts hiding them: their session no
     * longer counts as visible and their last-seen time is set to now, then each online friend
     * {@code recipients} accepts and who wants notices gets the "is now offline" notice. Does nothing
     * for a player who is not online.
     *
     * @param recipients tested on the main thread; pass {@code viewer -> false} to send no notice
     */
    @NotNull CompletableFuture<Void> announceLeft(@NotNull UUID player, @NotNull Predicate<UUID> recipients);
}
