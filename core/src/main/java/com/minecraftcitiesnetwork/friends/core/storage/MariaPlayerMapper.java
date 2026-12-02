package com.minecraftcitiesnetwork.friends.core.storage;

import java.time.Instant;
import java.util.UUID;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface MariaPlayerMapper extends PlayerMapper {

    @Override
    @Insert("""
            INSERT INTO FriendsPlayer (playerUuid, allowRequests, notifyOnJoin, showLastSeen, lastSeen, status)
            VALUES (#{player.playerUuid}, #{player.allowRequests}, #{player.notifyOnJoin},
                    #{player.showLastSeen}, #{player.lastSeen}, #{player.status})
            """)
    int insert(@Param("player") @NotNull PlayerEntity player);

    @Override
    @Select("""
            SELECT playerUuid, allowRequests, notifyOnJoin, showLastSeen, lastSeen, status
            FROM FriendsPlayer
            WHERE playerUuid = #{playerUuid}
            """)
    @ConstructorArgs({
            @Arg(column = "playerUuid", javaType = UUID.class),
            @Arg(column = "allowRequests", javaType = boolean.class),
            @Arg(column = "notifyOnJoin", javaType = boolean.class),
            @Arg(column = "showLastSeen", javaType = boolean.class),
            @Arg(column = "lastSeen", javaType = Instant.class),
            @Arg(column = "status", javaType = String.class)
    })
    @Nullable PlayerEntity selectByUuid(@Param("playerUuid") @NotNull UUID playerUuid);

    @Override
    @Update("""
            UPDATE FriendsPlayer
            SET lastSeen = #{lastSeen}
            WHERE playerUuid = #{playerUuid}
            """)
    int updateLastSeen(@Param("playerUuid") @NotNull UUID playerUuid, @Param("lastSeen") @NotNull Instant lastSeen);

    @Override
    @Update("""
            UPDATE FriendsPlayer
            SET allowRequests = #{allowRequests},
                notifyOnJoin = #{notifyOnJoin},
                showLastSeen = #{showLastSeen}
            WHERE playerUuid = #{playerUuid}
            """)
    int updateSettings(@Param("playerUuid") @NotNull UUID playerUuid,
                       @Param("allowRequests") boolean allowRequests,
                       @Param("notifyOnJoin") boolean notifyOnJoin,
                       @Param("showLastSeen") boolean showLastSeen);

    @Override
    @Update("""
            UPDATE FriendsPlayer
            SET status = #{status}
            WHERE playerUuid = #{playerUuid}
            """)
    int updateStatus(@Param("playerUuid") @NotNull UUID playerUuid, @Param("status") @Nullable String status);
}
