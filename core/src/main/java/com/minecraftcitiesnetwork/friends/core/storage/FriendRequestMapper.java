package com.minecraftcitiesnetwork.friends.core.storage;

import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** Reads and writes {@code FriendRequest}. The SQL lives on the vendor sub-interface. */
public interface FriendRequestMapper {

    int insert(@NotNull FriendRequestEntity request);

    /** Requests sent to this player, oldest first. */
    @NotNull List<FriendRequestEntity> selectByTarget(@NotNull UUID targetUuid);

    boolean exists(@NotNull UUID senderUuid, @NotNull UUID targetUuid);

    /** @return the number of rows deleted: 0 means there was no such request */
    int delete(@NotNull UUID senderUuid, @NotNull UUID targetUuid);
}
