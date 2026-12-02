package com.minecraftcitiesnetwork.friends.paper.placeholder;

import java.util.List;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Registers {@code %friends_*%} with PlaceholderAPI. The only class that names PlaceholderAPI's types:
 * it is created only when PlaceholderAPI is enabled.
 */
public final class FriendsExpansion extends PlaceholderExpansion {

    private final FriendPlaceholders placeholders;
    private final String version;

    public FriendsExpansion(@NotNull FriendPlaceholders placeholders, @NotNull String version) {
        this.placeholders = placeholders;
        this.version = version;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "friends";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Technofied";
    }

    @Override
    public @NotNull String getVersion() {
        return this.version;
    }

    /** Kept across a PlaceholderAPI reload: the expansion belongs to this plugin, not to an eCloud jar. */
    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @NotNull List<String> getPlaceholders() {
        return this.placeholders.parameters().stream().map(name -> "%friends_" + name + "%").toList();
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, @NotNull String params) {
        // PlaceholderAPI takes null for "not one of ours".
        return player == null ? "" : this.placeholders.resolve(player.getUniqueId(), params).orElse(null);
    }
}
