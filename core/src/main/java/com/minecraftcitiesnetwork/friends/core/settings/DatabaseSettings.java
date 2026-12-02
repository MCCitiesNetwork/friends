package com.minecraftcitiesnetwork.friends.core.settings;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Required;
import org.spongepowered.configurate.objectmapping.meta.Setting;

/**
 * {@code database.yml}. Read once at enable; not reloadable.
 *
 * @param url      the JDBC URL without its {@code jdbc:} prefix, for example
 *                 {@code mariadb://localhost:3306/friends}
 * @param username the database user
 * @param password the database password
 */
@ConfigSerializable
public record DatabaseSettings(
        @Setting("url") @Required @NotNull String url,
        @Setting("username") @Required @NotNull String username,
        @Setting("password") @Required @NotNull String password
) {
}
