package com.minecraftcitiesnetwork.friends.paper.player;

import com.minecraftcitiesnetwork.friends.core.friend.Presence;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.NotNull;

/**
 * Whether a viewer may be shown a player as online: the one rule behind every "online" Friends
 * shows, from the menus and {@code /friend list} to the notices and placeholders.
 */
@FunctionalInterface
public interface Visibility {

    boolean isOnlineTo(@NotNull UUID viewer, @NotNull UUID target);

    /** On the server, and no presence filter hides them from the viewer. */
    static @NotNull Visibility of(@NotNull Function<UUID, Optional<Audience>> onlinePlayers,
                                  @NotNull Presence presence) {
        return (viewer, target) -> onlinePlayers.apply(target).isPresent() && presence.canSee(viewer, target);
    }
}
