package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.core.DatabaseTestBase;
import com.minecraftcitiesnetwork.friends.core.name.FakePlayerNames;
import com.minecraftcitiesnetwork.friends.core.settings.CoreSettings;
import com.minecraftcitiesnetwork.friends.core.settings.DefaultPlayerSettings;
import com.minecraftcitiesnetwork.friends.core.storage.PlayerEntity;
import com.minecraftcitiesnetwork.friends.core.storage.SqlSessionWrapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;

abstract class FriendServiceTestBase extends DatabaseTestBase {

    protected static final Instant NOW = Instant.parse("2026-11-08T12:00:00Z");

    protected FakePlayerNames names;
    protected FriendCache cache;
    protected AtomicReference<CoreSettings> settings;
    protected RecordingFriendEvents events;
    protected Presence presence;
    protected RecordingPresenceNotices notices;
    protected FriendService service;

    @BeforeEach
    void buildService() {
        this.names = new FakePlayerNames();
        this.cache = new FriendCache();
        this.settings = new AtomicReference<>(new CoreSettings(new DefaultPlayerSettings(true, true, true), 64));
        this.events = new RecordingFriendEvents();
        // Runnable::run runs every task inline, so each future is complete when returned.
        this.presence = new Presence();
        this.notices = new RecordingPresenceNotices();
        this.service = new FriendService(database, this.cache, this.names, this.events, this.presence, this.notices, Runnable::run,
                Clock.fixed(NOW, ZoneOffset.UTC), this.settings, Logger.getLogger("test"));
    }

    /** A player who has joined before, with the given name and settings. */
    protected @NotNull UUID player(@NotNull String name, boolean allowRequests, boolean showLastSeen) {
        UUID uuid = UUID.randomUUID();
        this.names.with(uuid, name);
        try (SqlSessionWrapper session = database.openAutoCommitSession()) {
            session.playerMapper().insert(new PlayerEntity(uuid, allowRequests, true, showLastSeen, NOW, null));
        }
        return uuid;
    }

    protected @NotNull UUID player(@NotNull String name) {
        return player(name, true, true);
    }
}
