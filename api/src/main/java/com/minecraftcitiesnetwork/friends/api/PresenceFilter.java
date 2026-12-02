package com.minecraftcitiesnetwork.friends.api;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/**
 * Hides online players from some of their friends, for a plugin such as a vanish plugin. Register
 * one with {@link FriendsApi#addPresenceFilter}, and remove it before your plugin is disabled.
 *
 * <p>Friends shows, counts and announces a friend as online only to a viewer every filter lets see
 * them. A session that starts hidden leaves the player's last-seen time alone; tell Friends when
 * that changes with {@link FriendsApi#announceJoined} and {@link FriendsApi#announceLeft}.
 *
 * <p>Both methods are called from any thread, so they must be thread-safe and must not block.
 *
 * <p>This hides players in what Friends shows to players. {@link FriendsApi#cached} still returns
 * the profile of every online player, hidden or not: do not show a viewer anything built on it.
 */
public interface PresenceFilter {

    /**
     * Whether the player is hidden from anyone at all. Friends asks once per session, at
     * {@code PlayerJoinEvent}, priority {@code NORMAL} (and, for players already online when Friends
     * is enabled, one tick later, after every plugin has enabled): decide by priority {@code LOW}.
     */
    boolean isHidden(@NotNull UUID player);

    /**
     * Whether the viewer may know that the target is online. True for a target who is not hidden.
     * Friends asks whenever it shows the target as online, and last at {@code PlayerQuitEvent},
     * priority {@code MONITOR}, to choose who hears of the quit: keep answering for a quitting
     * player until that event is over.
     */
    boolean canSee(@NotNull UUID viewer, @NotNull UUID target);
}
