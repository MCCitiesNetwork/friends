package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.Setting;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Told about each friendship change after it is committed, on the database thread. The Paper
 * module turns these into Bukkit events; {@code core} knows nothing of Bukkit.
 */
public interface FriendEvents {

    default void requestSent(@NotNull FriendRequest request) {
    }

    default void accepted(@NotNull UUID accepter, @NotNull UUID sender) {
    }

    default void denied(@NotNull UUID denier, @NotNull UUID sender) {
    }

    default void removed(@NotNull UUID player, @NotNull UUID friend) {
    }

    default void statusChanged(@NotNull UUID player, @Nullable String status) {
    }

    default void settingChanged(@NotNull UUID player, @NotNull Setting setting, boolean value) {
    }
}
