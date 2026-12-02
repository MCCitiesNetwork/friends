package com.minecraftcitiesnetwork.friends.paper.gui;

import com.destroystokyo.paper.profile.PlayerProfile;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class SkinsTest {

    private static final int CAPACITY = 2;

    private final UUID alex = UUID.randomUUID();
    private final UUID sam = UUID.randomUUID();
    private final UUID kim = UUID.randomUUID();
    /** The time the test moves forward. */
    private Instant now = Instant.parse("2026-11-09T12:00:00Z");
    /** Each player's lookup, completed by the test. */
    private final Map<UUID, CompletableFuture<PlayerProfile>> lookups = new HashMap<>();
    /** How often each player's lookup was started. */
    private final Map<UUID, Integer> started = new HashMap<>();
    private final Skins.Lookup lookup = player -> {
        this.started.merge(player, 1, Integer::sum);
        return this.lookups.computeIfAbsent(player, id -> new CompletableFuture<>());
    };
    private final Skins skins = new Skins(this.lookup, () -> this.now, CAPACITY);

    /** A profile with an id that has a skin or has none. */
    private static @NotNull PlayerProfile profile(@NotNull UUID id, boolean skinned) {
        return (PlayerProfile) Proxy.newProxyInstance(PlayerProfile.class.getClassLoader(),
                new Class<?>[] {PlayerProfile.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getId" -> id;
                    case "hasTextures" -> skinned;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    /** Fails the player's pending lookup, and forgets it so the next lookup gets a new one. */
    private void fail(@NotNull UUID player) {
        this.lookups.remove(player).completeExceptionally(new IllegalStateException("Mojang is down"));
    }

    @Test
    void aFoundSkinIsKnownOnceTheLookupFinishes() {
        CompletableFuture<Void> done = this.skins.fetch(this.alex);
        Assertions.assertTrue(this.skins.known(this.alex).isEmpty());

        this.lookups.get(this.alex).complete(profile(this.alex, true));
        Assertions.assertTrue(done.isDone());
        Assertions.assertTrue(this.skins.known(this.alex).isPresent());
    }

    @Test
    void aPlayerBeingLookedUpIsNotLookedUpAgain() {
        this.skins.fetch(this.alex);
        this.skins.fetch(this.alex);
        this.skins.fetch(this.sam);
        Assertions.assertEquals(Map.of(this.alex, 1, this.sam, 1), this.started);
    }

    @Test
    void aKnownSkinIsNotLookedUp() {
        this.skins.remember(profile(this.alex, true));
        CompletableFuture<Void> done = this.skins.fetch(this.alex);
        Assertions.assertTrue(done.isDone());
        Assertions.assertEquals(Map.of(), this.started);
    }

    @Test
    void aFailedLookupFinishesQuietly() {
        CompletableFuture<Void> done = this.skins.fetch(this.alex);
        fail(this.alex);
        Assertions.assertTrue(done.isDone());
        Assertions.assertFalse(done.isCompletedExceptionally());
    }

    @Test
    void aFailedLookupIsTriedAgainOnlyOnceTheRetryDelayHasPassed() {
        this.skins.fetch(this.alex);
        fail(this.alex);

        this.now = this.now.plus(Skins.RETRY_AFTER).minusSeconds(1);
        this.skins.fetch(this.alex);
        Assertions.assertEquals(1, this.started.get(this.alex));

        this.now = this.now.plusSeconds(1);
        this.skins.fetch(this.alex);
        Assertions.assertEquals(2, this.started.get(this.alex));
    }

    @Test
    void aLookupThatFindsNoSkinWaitsLikeAFailedOne() {
        this.skins.fetch(this.alex);
        this.lookups.remove(this.alex).complete(profile(this.alex, false));

        this.skins.fetch(this.alex);
        Assertions.assertEquals(1, this.started.get(this.alex));
        Assertions.assertTrue(this.skins.known(this.alex).isEmpty());
    }

    @Test
    void aProfileWithoutASkinIsNotKept() {
        this.skins.remember(profile(this.alex, false));
        Assertions.assertTrue(this.skins.known(this.alex).isEmpty());
    }

    @Test
    void pastCapacityTheLeastRecentlyUsedSkinIsDropped() {
        this.skins.remember(profile(this.alex, true));
        this.skins.remember(profile(this.sam, true));
        this.skins.known(this.alex);
        this.skins.remember(profile(this.kim, true));

        Assertions.assertTrue(this.skins.known(this.alex).isPresent());
        Assertions.assertTrue(this.skins.known(this.sam).isEmpty());
        Assertions.assertTrue(this.skins.known(this.kim).isPresent());
    }

    @Test
    void aSkinThatArrivesAfterTheTimeoutIsStillKept() {
        Skins impatient = new Skins(this.lookup, () -> this.now, CAPACITY, Duration.ofMillis(1));
        impatient.fetch(this.alex).join();

        this.lookups.get(this.alex).complete(profile(this.alex, true));
        Assertions.assertTrue(impatient.known(this.alex).isPresent());
    }

    @Test
    void pastCapacityExpiredFailuresAreDropped() {
        this.skins.fetch(this.alex);
        fail(this.alex);
        this.now = this.now.plus(Skins.RETRY_AFTER);

        this.skins.fetch(this.sam);
        this.skins.fetch(this.kim);
        fail(this.sam);
        fail(this.kim);
        Assertions.assertEquals(CAPACITY, this.skins.failuresHeld());
    }
}
