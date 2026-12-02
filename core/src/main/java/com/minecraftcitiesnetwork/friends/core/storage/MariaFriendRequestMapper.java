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
import org.jetbrains.annotations.NotNull;

public interface MariaFriendRequestMapper extends FriendRequestMapper {

    @Override
    @Insert("""
            INSERT INTO FriendRequest (senderUuid, targetUuid, createdTime)
            VALUES (#{request.senderUuid}, #{request.targetUuid}, #{request.createdTime})
            """)
    int insert(@Param("request") @NotNull FriendRequestEntity request);

    @Override
    @Select("""
            SELECT senderUuid, targetUuid, createdTime
            FROM FriendRequest
            WHERE targetUuid = #{targetUuid}
            ORDER BY createdTime, senderUuid
            """)
    @ConstructorArgs({
            @Arg(column = "senderUuid", javaType = UUID.class),
            @Arg(column = "targetUuid", javaType = UUID.class),
            @Arg(column = "createdTime", javaType = Instant.class)
    })
    @NotNull List<FriendRequestEntity> selectByTarget(@Param("targetUuid") @NotNull UUID targetUuid);

    @Override
    @Select("""
            SELECT EXISTS(
                SELECT 1
                FROM FriendRequest
                WHERE senderUuid = #{senderUuid}
                AND targetUuid = #{targetUuid}
            )
            """)
    boolean exists(@Param("senderUuid") @NotNull UUID senderUuid, @Param("targetUuid") @NotNull UUID targetUuid);

    @Override
    @Delete("""
            DELETE FROM FriendRequest
            WHERE senderUuid = #{senderUuid}
            AND targetUuid = #{targetUuid}
            """)
    int delete(@Param("senderUuid") @NotNull UUID senderUuid, @Param("targetUuid") @NotNull UUID targetUuid);
}
