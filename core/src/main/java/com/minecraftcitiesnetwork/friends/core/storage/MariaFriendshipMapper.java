package com.minecraftcitiesnetwork.friends.core.storage;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface MariaFriendshipMapper extends FriendshipMapper {

    @Override
    @Insert("""
            INSERT INTO Friendship (playerUuid, friendUuid, favourite, createdTime)
            VALUES (#{friendship.playerUuid}, #{friendship.friendUuid}, #{friendship.favourite},
                    #{friendship.createdTime})
            """)
    int insert(@Param("friendship") @NotNull FriendshipEntity friendship);

    @Override
    @Select("""
            SELECT playerUuid, friendUuid, favourite, createdTime
            FROM Friendship
            WHERE playerUuid = #{playerUuid}
            AND friendUuid = #{friendUuid}
            """)
    @ConstructorArgs({
            @Arg(column = "playerUuid", javaType = UUID.class),
            @Arg(column = "friendUuid", javaType = UUID.class),
            @Arg(column = "favourite", javaType = boolean.class),
            @Arg(column = "createdTime", javaType = Instant.class)
    })
    @Nullable FriendshipEntity select(@Param("playerUuid") @NotNull UUID playerUuid,
                                      @Param("friendUuid") @NotNull UUID friendUuid);

    @Override
    @Select("""
            SELECT f.friendUuid, f.favourite, f.createdTime, p.lastSeen, p.showLastSeen, p.status
            FROM Friendship f
            JOIN FriendsPlayer p ON p.playerUuid = f.friendUuid
            WHERE f.playerUuid = #{playerUuid}
            ORDER BY f.createdTime, f.friendUuid
            """)
    @ConstructorArgs({
            @Arg(column = "friendUuid", javaType = UUID.class),
            @Arg(column = "favourite", javaType = boolean.class),
            @Arg(column = "createdTime", javaType = Instant.class),
            @Arg(column = "lastSeen", javaType = Instant.class),
            @Arg(column = "showLastSeen", javaType = boolean.class),
            @Arg(column = "status", javaType = String.class)
    })
    @NotNull List<FriendViewEntity> selectByPlayer(@Param("playerUuid") @NotNull UUID playerUuid);

    @Override
    @Delete("""
            DELETE FROM Friendship
            WHERE playerUuid = #{playerUuid}
            AND friendUuid = #{friendUuid}
            """)
    int delete(@Param("playerUuid") @NotNull UUID playerUuid, @Param("friendUuid") @NotNull UUID friendUuid);

    @Override
    @Update("""
            UPDATE Friendship
            SET favourite = #{favourite}
            WHERE playerUuid = #{playerUuid}
            AND friendUuid = #{friendUuid}
            """)
    int updateFavourite(@Param("playerUuid") @NotNull UUID playerUuid,
                        @Param("friendUuid") @NotNull UUID friendUuid,
                        @Param("favourite") boolean favourite);
}
