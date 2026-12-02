package com.minecraftcitiesnetwork.friends.paper.config;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Required;
import org.spongepowered.configurate.objectmapping.meta.Setting;

/** The chat parts of {@code config.yml}: join messages and page sizes. */
@ConfigSerializable
public record ChatSettings(
        @Setting("join-messages") @Required @NotNull JoinMessages joinMessages,
        @Setting("pagination") @Required @NotNull Pagination pagination
) {

    /** The fewest online friends or open requests that make a joining player hear about them. */
    @ConfigSerializable
    public record JoinMessages(
            @Setting("online-friends-minimum") int onlineFriendsMinimum,
            @Setting("requests-minimum") int requestsMinimum
    ) {
        public JoinMessages {
            onlineFriendsMinimum = Math.max(0, onlineFriendsMinimum);
            requestsMinimum = Math.max(0, requestsMinimum);
        }
    }

    /** Rows per page in the chat lists. */
    @ConfigSerializable
    public record Pagination(
            @Setting("friends-per-page") int friendsPerPage,
            @Setting("requests-per-page") int requestsPerPage
    ) {
        private static final int DEFAULT_PAGE_SIZE = 8;

        public Pagination {
            // 0 means the key is missing.
            if (friendsPerPage <= 0) {
                friendsPerPage = DEFAULT_PAGE_SIZE;
            }
            if (requestsPerPage <= 0) {
                requestsPerPage = DEFAULT_PAGE_SIZE;
            }
        }
    }
}
