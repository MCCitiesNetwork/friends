package com.minecraftcitiesnetwork.friends.core.settings;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Required;
import org.spongepowered.configurate.objectmapping.meta.Setting;

/**
 * {@code config.yml}.
 *
 * @param defaultSettings the settings a player starts with when they first join
 * @param statusMaxLength the longest status a player may set, from 1 to {@link #STATUS_COLUMN_LENGTH}
 */
@ConfigSerializable
public record CoreSettings(
        @Setting("default-settings") @Required @NotNull DefaultPlayerSettings defaultSettings,
        @Setting("status-max-length") int statusMaxLength
) {

    /** The width of the status column; a longer status could not be stored. */
    public static final int STATUS_COLUMN_LENGTH = 64;

    public CoreSettings {
        // 0 means the key is missing. A negative limit is never what an operator meant either.
        if (statusMaxLength <= 0 || statusMaxLength > STATUS_COLUMN_LENGTH) {
            statusMaxLength = STATUS_COLUMN_LENGTH;
        }
    }
}
