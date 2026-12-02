package com.minecraftcitiesnetwork.friends.api;

import org.jetbrains.annotations.NotNull;

/**
 * A player's own choices about how Friends treats them.
 *
 * @param allowRequests whether other players may send them friend requests
 * @param notifyOnJoin  whether they are told when a friend joins or leaves
 * @param showLastSeen  whether their friends may see when they were last online
 */
public record PlayerSettings(boolean allowRequests, boolean notifyOnJoin, boolean showLastSeen) {

    /** The value of one setting. */
    public boolean get(@NotNull Setting setting) {
        return switch (setting) {
            case ALLOW_REQUESTS -> this.allowRequests;
            case NOTIFY_ON_JOIN -> this.notifyOnJoin;
            case SHOW_LAST_SEEN -> this.showLastSeen;
        };
    }

    /** A copy with one setting changed. */
    public @NotNull PlayerSettings with(@NotNull Setting setting, boolean value) {
        return switch (setting) {
            case ALLOW_REQUESTS -> new PlayerSettings(value, this.notifyOnJoin, this.showLastSeen);
            case NOTIFY_ON_JOIN -> new PlayerSettings(this.allowRequests, value, this.showLastSeen);
            case SHOW_LAST_SEEN -> new PlayerSettings(this.allowRequests, this.notifyOnJoin, value);
        };
    }
}
