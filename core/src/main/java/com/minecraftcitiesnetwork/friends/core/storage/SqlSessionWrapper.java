package com.minecraftcitiesnetwork.friends.core.storage;

import java.io.Closeable;
import org.apache.ibatis.session.SqlSession;
import org.jetbrains.annotations.NotNull;

/** One unit of work against the database, with typed access to the mappers. Always close it. */
public interface SqlSessionWrapper extends Closeable {

    @NotNull SqlSession session();

    /** Commits the work so far; closing without a commit rolls it back. */
    default void commit() {
        session().commit();
    }

    @NotNull PlayerMapper playerMapper();

    @NotNull FriendshipMapper friendshipMapper();

    @NotNull FriendRequestMapper friendRequestMapper();

    @Override
    void close();
}
