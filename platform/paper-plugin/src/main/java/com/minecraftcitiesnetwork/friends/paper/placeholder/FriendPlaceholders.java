package com.minecraftcitiesnetwork.friends.paper.placeholder;

import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.paper.message.Durations;
import com.minecraftcitiesnetwork.friends.paper.message.MessageKeys;
import com.minecraftcitiesnetwork.friends.paper.player.Visibility;
import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;

/**
 * The values behind {@code %friends_<parameter>%}. Reads cached profiles only, so a placeholder never
 * waits on the database. Names no PlaceholderAPI or Bukkit type.
 */
public final class FriendPlaceholders {

    private final Function<UUID, Optional<FriendProfile>> cached;
    private final Visibility visibility;
    private final MessageContainer messages;
    private final Clock clock;

    public FriendPlaceholders(@NotNull Function<UUID, Optional<FriendProfile>> cached, @NotNull Visibility visibility,
                              @NotNull MessageContainer messages, @NotNull Clock clock) {
        this.cached = cached;
        this.visibility = visibility;
        this.messages = messages;
        this.clock = clock;
        fillValues();
    }

    /** Every placeholder, in the order PlaceholderAPI lists them, and how each is worked out. */
    private final Map<String, Function<FriendProfile, String>> values = new LinkedHashMap<>();

    private void fillValues() {
        this.values.put("status", profile -> profile.status() != null ? profile.status()
                : this.messages.plaintextMessageFor(MessageKeys.PLACEHOLDER_NO_STATUS));
        this.values.put("friendstotal", profile -> String.valueOf(profile.friends().size()));
        this.values.put("friendsonline", profile -> String.valueOf(profile.friends().stream()
                .filter(friend -> this.visibility.isOnlineTo(profile.uuid(), friend.uuid())).count()));
        this.values.put("openrequests", profile -> String.valueOf(profile.incomingRequests().size()));
        this.values.put("invites", profile -> String.valueOf(profile.settings().allowRequests()));
        this.values.put("notifies", profile -> String.valueOf(profile.settings().notifyOnJoin()));
        this.values.put("showlastseen", profile -> String.valueOf(profile.settings().showLastSeen()));
        this.values.put("lastseen", profile -> PlainTextComponentSerializer.plainText().serialize(
                Durations.format(this.messages, Duration.between(profile.lastSeen(), this.clock.instant()))));
    }

    /** The parameter names, for PlaceholderAPI's list. */
    public @NotNull Set<String> parameters() {
        return this.values.keySet();
    }

    /**
     * @return the value, or an empty string for a player with no cached profile; an empty Optional
     *         for an unknown parameter, which PlaceholderAPI then leaves as typed
     */
    public @NotNull Optional<String> resolve(@NotNull UUID player, @NotNull String parameter) {
        return Optional.ofNullable(this.values.get(parameter.toLowerCase(Locale.ROOT)))
                .map(value -> this.cached.apply(player).map(value).orElse(""));
    }
}
