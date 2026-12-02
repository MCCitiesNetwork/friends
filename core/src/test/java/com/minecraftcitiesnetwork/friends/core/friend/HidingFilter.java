package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.PresenceFilter;
import java.util.Set;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** Hides {@code hidden} from everyone but {@code seers}. */
record HidingFilter(@NotNull UUID hidden, @NotNull Set<UUID> seers) implements PresenceFilter {

    @Override
    public boolean isHidden(@NotNull UUID player) {
        return player.equals(this.hidden);
    }

    @Override
    public boolean canSee(@NotNull UUID viewer, @NotNull UUID target) {
        return !target.equals(this.hidden) || this.seers.contains(viewer);
    }
}
