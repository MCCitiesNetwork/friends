package com.minecraftcitiesnetwork.friends.paper.player;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.paper.config.ChatSettings;
import com.minecraftcitiesnetwork.friends.paper.message.FriendReplies;
import com.minecraftcitiesnetwork.friends.paper.message.MessageKeys;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Predicate;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Tells friends when a player joins or leaves, and tells a joining player what is waiting. A friend
 * is only told about, and only counts, a player the presence filters let them see. Main thread only.
 */
public final class FriendNotifier implements Listener {

    private final Function<UUID, Optional<FriendProfile>> cached;
    private final FriendReplies replies;
    private final AtomicReference<ChatSettings> settings;
    private final Function<UUID, Optional<Audience>> onlinePlayers;
    private final Visibility visibility;

    /**
     * @param cached        the cached profile of an online player
     * @param onlinePlayers the online player with a UUID, if they are online
     * @param visibility    who may be shown which player as online
     */
    public FriendNotifier(@NotNull Function<UUID, Optional<FriendProfile>> cached, @NotNull FriendReplies replies,
                          @NotNull AtomicReference<ChatSettings> settings,
                          @NotNull Function<UUID, Optional<Audience>> onlinePlayers,
                          @NotNull Visibility visibility) {
        this.cached = cached;
        this.replies = replies;
        this.settings = settings;
        this.onlinePlayers = onlinePlayers;
        this.visibility = visibility;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(@NotNull PlayerJoinEvent event) {
        // Loaded at pre-login. If that failed there is nothing to announce; the retry at join loads it.
        this.cached.apply(event.getPlayer().getUniqueId()).ifPresent(this::announceJoin);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(@NotNull PlayerQuitEvent event) {
        this.cached.apply(event.getPlayer().getUniqueId()).ifPresent(this::announceQuit);
    }

    /** For {@code FriendsApi.announceJoined} and {@code announceLeft}: tells the friends {@code recipients} accepts. */
    public void announce(@NotNull UUID player, boolean joined, @NotNull Predicate<UUID> recipients) {
        this.cached.apply(player).ifPresent(profile -> tellFriends(profile, joined, recipients));
    }

    /** Tells the friends who can see the joiner, and tells the joiner how many friends they can see. */
    void announceJoin(@NotNull FriendProfile profile) {
        UUID joiner = profile.uuid();
        tellFriends(profile, true, friend -> this.visibility.isOnlineTo(friend, joiner));
        int onlineFriends = (int) profile.friends().stream()
                .filter(friend -> this.visibility.isOnlineTo(joiner, friend.uuid()))
                .count();
        this.onlinePlayers.apply(joiner).ifPresent(audience -> greet(audience, profile, onlineFriends));
    }

    /** Tells the friends who could see the player that they left; the player is still online here. */
    void announceQuit(@NotNull FriendProfile profile) {
        UUID quitter = profile.uuid();
        tellFriends(profile, false, friend -> this.visibility.isOnlineTo(friend, quitter));
    }

    private void greet(@NotNull Audience joiner, @NotNull FriendProfile profile, int onlineFriends) {
        ChatSettings.JoinMessages minimums = this.settings.get().joinMessages();
        if (onlineFriends > 0 && onlineFriends >= minimums.onlineFriendsMinimum()) {
            joiner.sendMessage(this.replies.count(MessageKeys.JOIN_ONLINE_FRIENDS_ONE,
                    MessageKeys.JOIN_ONLINE_FRIENDS_MANY, onlineFriends));
        }
        int requests = profile.incomingRequests().size();
        if (requests > 0 && requests >= minimums.requestsMinimum()) {
            joiner.sendMessage(this.replies.count(MessageKeys.JOIN_REQUESTS_ONE, MessageKeys.JOIN_REQUESTS_MANY,
                    requests));
        }
    }

    /**
     * Sends the joined or left notice about the player to each online friend who wants notices and
     * whom {@code recipients} accepts. Offline friends are skipped first, so the filters and
     * {@code recipients}, which other plugins wrote, are only asked about friends who are online.
     */
    private void tellFriends(@NotNull FriendProfile profile, boolean joined, @NotNull Predicate<UUID> recipients) {
        Component notice = this.replies.message(joined ? MessageKeys.NOTIFY_JOINED : MessageKeys.NOTIFY_LEFT,
                profile.name());
        for (Friend friend : profile.friends()) {
            UUID uuid = friend.uuid();
            this.onlinePlayers.apply(uuid)
                    .filter(audience -> wantsNotices(uuid) && recipients.test(uuid))
                    .ifPresent(audience -> audience.sendMessage(notice));
        }
    }

    private boolean wantsNotices(@NotNull UUID friend) {
        return this.cached.apply(friend).map(profile -> profile.settings().notifyOnJoin()).orElse(false);
    }
}
