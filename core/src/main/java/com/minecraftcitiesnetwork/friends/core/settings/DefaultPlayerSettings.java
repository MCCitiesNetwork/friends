package com.minecraftcitiesnetwork.friends.core.settings;

import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Setting;

/**
 * The settings a player starts with, from {@code config.yml}. A separate record from
 * {@link PlayerSettings} so the public API carries no Configurate annotations.
 */
@ConfigSerializable
public record DefaultPlayerSettings(
        @Setting("allow-requests") boolean allowRequests,
        @Setting("notify-on-join") boolean notifyOnJoin,
        @Setting("show-last-seen") boolean showLastSeen
) {

    public @NotNull PlayerSettings toPlayerSettings() {
        return new PlayerSettings(this.allowRequests, this.notifyOnJoin, this.showLastSeen);
    }
}
