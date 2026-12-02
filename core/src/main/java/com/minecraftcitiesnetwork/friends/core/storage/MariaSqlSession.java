package com.minecraftcitiesnetwork.friends.core.storage;

import org.apache.ibatis.session.SqlSession;
import org.jetbrains.annotations.NotNull;

/** A {@link SqlSessionWrapper} for MariaDB. */
public record MariaSqlSession(@NotNull SqlSession session) implements SqlSessionWrapper {

    @Override
    public @NotNull PlayerMapper playerMapper() {
        return this.session.getMapper(MariaPlayerMapper.class);
    }

    @Override
    public @NotNull FriendshipMapper friendshipMapper() {
        return this.session.getMapper(MariaFriendshipMapper.class);
    }

    @Override
    public @NotNull FriendRequestMapper friendRequestMapper() {
        return this.session.getMapper(MariaFriendRequestMapper.class);
    }

    @Override
    public void close() {
        this.session.close();
    }
}
