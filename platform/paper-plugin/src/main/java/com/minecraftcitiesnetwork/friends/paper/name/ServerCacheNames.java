package com.minecraftcitiesnetwork.friends.paper.name;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.minecraftcitiesnetwork.friends.core.name.PlayerNames;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Server;
import org.jetbrains.annotations.NotNull;

/**
 * Player names from Paper's user cache, for servers without Namebook. It reads the cache the way
 * Namebook's own fallback does.
 *
 * <p>{@code OfflinePlayer} is never used: on Paper 26.3, for a player missing from the user cache,
 * {@code OfflinePlayer#getName()} loads that player's data file from disk on every call. Nothing
 * here goes to the network either: {@code completeFromCache(true, ...)} may ask Mojang for an
 * unknown name.
 */
public final class ServerCacheNames implements PlayerNames {

    private final Server server;

    public ServerCacheNames(@NotNull Server server) {
        this.server = server;
    }

    @Override
    public @NotNull Map<UUID, Optional<String>> namesOf(@NotNull Collection<UUID> players) {
        Map<UUID, Optional<String>> names = new LinkedHashMap<>();
        for (UUID player : players) {
            names.put(player, nameOf(player));
        }
        return names;
    }

    private @NotNull Optional<String> nameOf(@NotNull UUID player) {
        try {
            PlayerProfile profile = this.server.createProfile(player);
            return profile.completeFromCache()
                    ? Optional.ofNullable(profile.getName()).filter(name -> !name.isEmpty())
                    : Optional.empty();
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    @Override
    public @NotNull Optional<UUID> uuidOf(@NotNull String name) {
        try {
            PlayerProfile profile = this.server.createProfile(name);
            return profile.completeFromCache(false, true) ? Optional.ofNullable(profile.getId()) : Optional.empty();
        } catch (RuntimeException ex) {
            // createProfile rejects a name that is not a valid player name.
            return Optional.empty();
        }
    }
}
