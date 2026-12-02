package com.minecraftcitiesnetwork.friends.api;

/** A per-player switch in {@link PlayerSettings}. */
public enum Setting {
    /** Whether other players may send this player friend requests. */
    ALLOW_REQUESTS,
    /** Whether this player is told when a friend joins or leaves. */
    NOTIFY_ON_JOIN,
    /** Whether this player's friends may see when they were last online. */
    SHOW_LAST_SEEN
}
