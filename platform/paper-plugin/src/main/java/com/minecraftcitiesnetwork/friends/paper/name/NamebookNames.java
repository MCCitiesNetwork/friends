package com.minecraftcitiesnetwork.friends.paper.name;

import com.minecraftcitiesnetwork.friends.core.name.PlayerNames;
import com.minecraftcitiesnetwork.namebook.api.Namebook;
import com.minecraftcitiesnetwork.namebook.api.NamebookFinder;
import java.time.Duration;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.plugin.ServicesManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Player names from Namebook. This is the only class that names Namebook's types, so load it only
 * after checking Namebook is installed: without it, these types do not exist.
 *
 * <p>Waiting on Namebook's futures is safe: they complete on Namebook's own thread and never
 * exceptionally, and this class is only called on Friends' database thread. A lookup that takes
 * longer than the timeout counts as unknown, so a stuck Namebook cannot hold that thread.
 */
public final class NamebookNames implements PlayerNames {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final Namebook namebook;
    private final Duration timeout;
    private final Logger logger;

    NamebookNames(@NotNull Namebook namebook, @NotNull Duration timeout, @NotNull Logger logger) {
        this.namebook = namebook;
        this.timeout = timeout;
        this.logger = logger;
    }

    /** Null when Namebook is installed but has not registered its service. */
    public static @Nullable NamebookNames find(@NotNull ServicesManager services, @NotNull Logger logger) {
        return NamebookFinder.find(services).map(namebook -> new NamebookNames(namebook, TIMEOUT, logger)).orElse(null);
    }

    @Override
    public @NotNull Map<UUID, Optional<String>> namesOf(@NotNull Collection<UUID> players) {
        if (players.isEmpty()) {
            return Map.of();
        }
        try {
            return this.namebook.namesOf(players).get(this.timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException | ExecutionException ex) {
            this.logger.log(Level.FINE, "Namebook did not answer; treating the names as unknown", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        Map<UUID, Optional<String>> unknown = new LinkedHashMap<>();
        players.forEach(player -> unknown.put(player, Optional.empty()));
        return unknown;
    }

    @Override
    public @NotNull Optional<UUID> uuidOf(@NotNull String name) {
        try {
            return this.namebook.uuidOf(name).get(this.timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException | ExecutionException ex) {
            this.logger.log(Level.FINE, "Namebook did not answer; treating the name as unknown", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        return Optional.empty();
    }
}
