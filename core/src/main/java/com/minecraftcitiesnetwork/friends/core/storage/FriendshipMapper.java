package com.minecraftcitiesnetwork.friends.core.storage;

import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Reads and writes {@code Friendship}. The SQL lives on the vendor sub-interface. */
public interface FriendshipMapper {

    int insert(@NotNull FriendshipEntity friendship);

    /** The player's side of the friendship, or null when they are not friends. */
    @Nullable FriendshipEntity select(@NotNull UUID playerUuid, @NotNull UUID friendUuid);

    /** The player's friends joined to each friend's row, oldest friendship first. */
    @NotNull List<FriendViewEntity> selectByPlayer(@NotNull UUID playerUuid);

    /** @return the number of rows deleted: 0 means there was no such friendship */
    int delete(@NotNull UUID playerUuid, @NotNull UUID friendUuid);

    /** @return the number of rows changed: 0 means there is no such friendship */
    int updateFavourite(@NotNull UUID playerUuid, @NotNull UUID friendUuid, boolean favourite);
}
