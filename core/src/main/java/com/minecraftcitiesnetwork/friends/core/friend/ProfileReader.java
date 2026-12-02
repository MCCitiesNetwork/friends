package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.core.name.PlayerNames;
import com.minecraftcitiesnetwork.friends.core.storage.FriendRequestEntity;
import com.minecraftcitiesnetwork.friends.core.storage.FriendViewEntity;
import com.minecraftcitiesnetwork.friends.core.storage.PlayerEntity;
import com.minecraftcitiesnetwork.friends.core.storage.SqlSessionWrapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Builds a {@link FriendProfile} from the database and the name source. */
final class ProfileReader {

    private final PlayerNames names;

    ProfileReader(@NotNull PlayerNames names) {
        this.names = names;
    }

    /** Empty when the player has no row. Asks the name source once, for every name the profile shows. */
    @NotNull Optional<FriendProfile> read(@NotNull SqlSessionWrapper session, @NotNull UUID player) {
        PlayerEntity row = session.playerMapper().selectByUuid(player);
        if (row == null) {
            return Optional.empty();
        }
        List<FriendViewEntity> friendRows = session.friendshipMapper().selectByPlayer(player);
        List<FriendRequestEntity> requestRows = session.friendRequestMapper().selectByTarget(player);

        List<UUID> named = new ArrayList<>();
        named.add(player);
        friendRows.forEach(friend -> named.add(friend.friendUuid()));
        requestRows.forEach(request -> named.add(request.senderUuid()));
        Map<UUID, Optional<String>> known = this.names.namesOf(named);

        List<Friend> friends = friendRows.stream()
                .map(friend -> new Friend(friend.friendUuid(), nameIn(known, friend.friendUuid()),
                        friend.favourite(), friend.createdTime(),
                        // The friend's choice, applied here so no caller has to remember it.
                        friend.showLastSeen() ? friend.lastSeen() : null,
                        friend.status()))
                .toList();
        List<FriendRequest> requests = requestRows.stream()
                .map(request -> new FriendRequest(request.senderUuid(), nameIn(known, request.senderUuid()),
                        request.targetUuid(), request.createdTime()))
                .toList();
        return Optional.of(new FriendProfile(player, nameIn(known, player),
                row.settings(),
                row.lastSeen(), row.status(), friends, requests));
    }

    private static @Nullable String nameIn(@NotNull Map<UUID, Optional<String>> known, @NotNull UUID player) {
        return known.getOrDefault(player, Optional.empty()).orElse(null);
    }
}
