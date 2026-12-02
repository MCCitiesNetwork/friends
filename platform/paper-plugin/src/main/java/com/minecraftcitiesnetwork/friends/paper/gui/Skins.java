package com.minecraftcitiesnetwork.friends.paper.gui;

import com.destroystokyo.paper.profile.PlayerProfile;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.jetbrains.annotations.NotNull;

/**
 * Skins for the menus' heads. Paper's cache rarely holds an offline player's skin, so missing ones
 * are looked up from Mojang off the main thread and kept, up to a capacity, until the server stops.
 * Lookups finish on other threads, so every map is safe to share.
 */
public final class Skins {

    /** How long a failed lookup, or one that found no skin, waits before it is tried again. */
    static final Duration RETRY_AFTER = Duration.ofMinutes(5);
    private static final Duration LOOKUP_TIMEOUT = Duration.ofSeconds(10);

    /** Looks up a player's profile, skin included. Must not block the calling thread. */
    @FunctionalInterface
    public interface Lookup {
        @NotNull CompletableFuture<PlayerProfile> profileOf(@NotNull UUID player);
    }

    private final Lookup lookup;
    private final InstantSource clock;
    private final int capacity;
    private final Duration timeout;
    /** Least recently used first; reads reorder it, so every access goes through the lock. */
    private final Map<UUID, PlayerProfile> known;
    private final Map<UUID, CompletableFuture<Void>> pending = new ConcurrentHashMap<>();
    private final Map<UUID, Instant> failedAt = new ConcurrentHashMap<>();
    /** When {@link #failed} last dropped expired failures; at most once per {@link #RETRY_AFTER}. */
    private volatile Instant prunedAt = Instant.EPOCH;

    public Skins(@NotNull Lookup lookup, @NotNull InstantSource clock, int capacity) {
        this(lookup, clock, capacity, LOOKUP_TIMEOUT);
    }

    Skins(@NotNull Lookup lookup, @NotNull InstantSource clock, int capacity, @NotNull Duration timeout) {
        this.lookup = lookup;
        this.clock = clock;
        this.capacity = capacity;
        this.timeout = timeout;
        this.known = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, PlayerProfile> eldest) {
                return size() > capacity;
            }
        });
    }

    /** A profile carrying the player's skin, when one is known. */
    public @NotNull Optional<PlayerProfile> known(@NotNull UUID player) {
        return Optional.ofNullable(this.known.get(player));
    }

    /** Keeps the profile's skin. A profile without a skin, or without an id, is ignored. */
    public void remember(@NotNull PlayerProfile profile) {
        UUID id = profile.getId();
        if (id != null && profile.hasTextures()) {
            this.known.put(id, profile);
            this.failedAt.remove(id);
        }
    }

    /**
     * Looks up the player's skin, unless it is known or their last lookup failed within
     * {@link #RETRY_AFTER}. Completes, never exceptionally, once the lookup has finished.
     */
    public @NotNull CompletableFuture<Void> fetch(@NotNull UUID player) {
        if (this.known.containsKey(player) || waiting(player)) {
            return CompletableFuture.completedFuture(null);
        }
        CompletableFuture<Void> running = this.pending.get(player);
        return running != null ? running : start(player);
    }

    /** How many failed lookups are held, for tests. */
    int failuresHeld() {
        return this.failedAt.size();
    }

    /** Whether the player's last lookup failed within {@link #RETRY_AFTER}. */
    private boolean waiting(@NotNull UUID player) {
        Instant failed = this.failedAt.get(player);
        return failed != null && this.clock.instant().isBefore(failed.plus(RETRY_AFTER));
    }

    private @NotNull CompletableFuture<Void> start(@NotNull UUID player) {
        CompletableFuture<PlayerProfile> request = this.lookup.profileOf(player);
        // Kept whenever it arrives, so a skin that comes after the timeout is not wasted.
        request.thenAccept(this::remember);
        CompletableFuture<Void> started = request.copy()
                .orTimeout(this.timeout.toMillis(), TimeUnit.MILLISECONDS)
                .handle((profile, failure) -> {
                    if (failure != null || !profile.hasTextures()) {
                        failed(player);
                    }
                    return null;
                });
        CompletableFuture<Void> raced = this.pending.putIfAbsent(player, started);
        if (raced != null) {
            return raced;
        }
        // Registered after the put, so a lookup that has already finished is still removed.
        started.whenComplete((done, failure) -> this.pending.remove(player, started));
        return started;
    }

    /**
     * Records the failure. Past capacity, drops the failures whose retry delay has passed, at most
     * once per delay: a burst of fresh failures would otherwise scan the whole map every time.
     */
    private void failed(@NotNull UUID player) {
        Instant now = this.clock.instant();
        this.failedAt.put(player, now);
        if (this.failedAt.size() > this.capacity && !now.isBefore(this.prunedAt.plus(RETRY_AFTER))) {
            this.prunedAt = now;
            this.failedAt.values().removeIf(at -> !now.isBefore(at.plus(RETRY_AFTER)));
        }
    }
}
