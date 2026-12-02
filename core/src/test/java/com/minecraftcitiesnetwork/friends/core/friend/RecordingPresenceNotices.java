package com.minecraftcitiesnetwork.friends.core.friend;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;

/** Records each notice it is asked to send, as "joined <uuid>" or "left <uuid>". */
final class RecordingPresenceNotices implements PresenceNotices {

    final List<String> recorded = new ArrayList<>();

    @Override
    public void announce(@NotNull UUID player, boolean joined, @NotNull Predicate<UUID> recipients) {
        this.recorded.add((joined ? "joined " : "left ") + player);
    }
}
