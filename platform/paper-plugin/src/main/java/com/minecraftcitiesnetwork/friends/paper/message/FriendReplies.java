package com.minecraftcitiesnetwork.friends.paper.message;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.api.result.AcceptResult;
import com.minecraftcitiesnetwork.friends.api.result.DenyResult;
import com.minecraftcitiesnetwork.friends.api.result.FavouriteResult;
import com.minecraftcitiesnetwork.friends.api.result.RemoveResult;
import com.minecraftcitiesnetwork.friends.api.result.SendRequestResult;
import com.minecraftcitiesnetwork.friends.api.result.StatusResult;
import com.minecraftcitiesnetwork.friends.paper.config.ChatSettings;
import com.minecraftcitiesnetwork.friends.paper.friend.FriendSort;
import com.minecraftcitiesnetwork.friends.paper.friend.Paging;
import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Every chat reply Friends sends, built from {@code messages.yml}. Names no Bukkit type: whether a
 * player is online comes in as a predicate, and time from a clock.
 */
public final class FriendReplies {

    private static final String PLAYER = "player";

    private final MessageContainer messages;
    private final AtomicReference<ChatSettings> settings;
    private final Clock clock;

    public FriendReplies(@NotNull MessageContainer messages, @NotNull AtomicReference<ChatSettings> settings,
                         @NotNull Clock clock) {
        this.messages = messages;
        this.settings = settings;
        this.clock = clock;
    }

    public @NotNull Component sent(@NotNull SendRequestResult result, @Nullable String typedName) {
        return switch (result) {
            case SendRequestResult.Sent ignored -> message(MessageKeys.REQUEST_SENT, typedName);
            case SendRequestResult.Self ignored -> message(MessageKeys.COMMON_NOT_YOURSELF);
            case SendRequestResult.NotFound ignored -> message(MessageKeys.COMMON_NEVER_JOINED, typedName);
            case SendRequestResult.AlreadyFriends ignored -> message(MessageKeys.REQUEST_ALREADY_FRIENDS, typedName);
            case SendRequestResult.AlreadyRequested ignored ->
                    message(MessageKeys.REQUEST_ALREADY_REQUESTED, typedName);
            case SendRequestResult.TheyRequestedYou ignored -> withButtons(MessageKeys.REQUEST_THEY_REQUESTED_YOU,
                    typedName);
            case SendRequestResult.TargetBlocksRequests ignored ->
                    message(MessageKeys.REQUEST_BLOCKS_REQUESTS, typedName);
        };
    }

    public @NotNull Component accepted(@NotNull AcceptResult result, @Nullable String typedName) {
        return switch (result) {
            case AcceptResult.Accepted ignored -> message(MessageKeys.ACCEPT_ACCEPTED, typedName);
            case AcceptResult.NoRequest ignored -> message(MessageKeys.ACCEPT_NO_REQUEST, typedName);
        };
    }

    public @NotNull Component denied(@NotNull DenyResult result, @Nullable String typedName) {
        return switch (result) {
            case DenyResult.Denied ignored -> message(MessageKeys.DENY_DENIED, typedName);
            case DenyResult.NoRequest ignored -> message(MessageKeys.DENY_NO_REQUEST, typedName);
        };
    }

    public @NotNull Component removed(@NotNull RemoveResult result, @Nullable String typedName) {
        return switch (result) {
            case RemoveResult.Removed ignored -> message(MessageKeys.REMOVE_REMOVED, typedName);
            case RemoveResult.NotFriends ignored -> message(MessageKeys.REMOVE_NOT_FRIENDS, typedName);
        };
    }

    public @NotNull Component favourite(@NotNull FavouriteResult result, @Nullable String typedName) {
        return switch (result) {
            case FavouriteResult.Favourited ignored -> message(MessageKeys.FAVOURITE_ADDED, typedName);
            case FavouriteResult.Unfavourited ignored -> message(MessageKeys.FAVOURITE_REMOVED, typedName);
            case FavouriteResult.NotFriends ignored -> message(MessageKeys.FAVOURITE_NOT_FRIENDS, typedName);
        };
    }

    public @NotNull Component status(@NotNull StatusResult result) {
        return switch (result) {
            case StatusResult.Set set -> this.messages.messageFor(MessageKeys.STATUS_SET,
                    MessageContainer.value("status", set.status()));
            case StatusResult.Cleared ignored -> message(MessageKeys.STATUS_CLEARED);
            case StatusResult.TooLong tooLong -> this.messages.messageFor(MessageKeys.STATUS_TOO_LONG,
                    MessageContainer.value("max", String.valueOf(tooLong.maxLength())));
        };
    }

    public @NotNull Component setting(@NotNull Setting setting, boolean value) {
        return message(switch (setting) {
            case ALLOW_REQUESTS -> value ? MessageKeys.SETTING_REQUESTS_ON : MessageKeys.SETTING_REQUESTS_OFF;
            case NOTIFY_ON_JOIN -> value ? MessageKeys.SETTING_NOTIFY_ON : MessageKeys.SETTING_NOTIFY_OFF;
            case SHOW_LAST_SEEN -> value ? MessageKeys.SETTING_LAST_SEEN_ON : MessageKeys.SETTING_LAST_SEEN_OFF;
        });
    }

    /** A friend request notice with clickable accept and deny. */
    public @NotNull Component requestReceived(@Nullable String senderName) {
        return withButtons(MessageKeys.REQUEST_RECEIVED, senderName);
    }

    /**
     * One page of the player's friends, in the menus' default order: favourites first, then online
     * friends, then by name. A single line when the list is empty or the page does not exist.
     */
    public @NotNull List<Component> friendList(@NotNull FriendProfile profile, int page,
                                               @NotNull Predicate<UUID> online) {
        List<Friend> friends = new ArrayList<>(profile.friends());
        friends.sort(FriendSort.FAVOURITES.comparator(online, false));
        return page(friends, page, this.settings.get().pagination().friendsPerPage(), ListKeys.FRIENDS,
                friend -> friendRow(friend, online.test(friend.uuid())));
    }

    /** One page of the player's open requests, each with clickable accept and deny. */
    public @NotNull List<Component> requestList(@NotNull FriendProfile profile, int page) {
        return page(profile.incomingRequests(), page, this.settings.get().pagination().requestsPerPage(),
                ListKeys.REQUESTS, request -> withButtons(MessageKeys.REQUESTS_ROW, request.senderName()));
    }

    /** A message with a {@code <count>}, choosing the singular or plural key. */
    public @NotNull Component count(@NotNull String oneKey, @NotNull String manyKey, int count) {
        return Durations.count(this.messages, oneKey, manyKey, count);
    }

    /** How long ago {@code since} was, or the hidden text when it is null. */
    public @NotNull Component since(@Nullable Instant since) {
        return since == null
                ? message(MessageKeys.TIME_HIDDEN)
                : Durations.format(this.messages, Duration.between(since, this.clock.instant()));
    }

    /** A {@code <tag>} holding a player's name as plain text, or the unknown-name text when it is null. */
    public @NotNull TagResolver name(@NotNull String tag, @Nullable String name) {
        return name == null
                ? MessageContainer.markup(tag, message(MessageKeys.COMMON_UNKNOWN_NAME))
                : MessageContainer.value(tag, name);
    }

    public @NotNull Component message(@NotNull String key) {
        return this.messages.messageFor(key);
    }

    /** A message with a {@code <player>}; a null name shows the unknown-name text. */
    public @NotNull Component message(@NotNull String key, @Nullable String playerName) {
        return this.messages.messageFor(key, name(PLAYER, playerName));
    }

    /** The messages and command of one paged chat list. */
    private record ListKeys(@NotNull String empty, @NotNull String noSuchPage, @NotNull String header,
                            @NotNull String footer, @NotNull String previous, @NotNull String next,
                            @NotNull String command) {

        static final ListKeys FRIENDS = new ListKeys(MessageKeys.LIST_EMPTY, MessageKeys.LIST_NO_SUCH_PAGE,
                MessageKeys.LIST_HEADER, MessageKeys.LIST_FOOTER, MessageKeys.LIST_PREVIOUS, MessageKeys.LIST_NEXT,
                "/friend list ");
        static final ListKeys REQUESTS = new ListKeys(MessageKeys.REQUESTS_EMPTY, MessageKeys.REQUESTS_NO_SUCH_PAGE,
                MessageKeys.REQUESTS_HEADER, MessageKeys.REQUESTS_FOOTER, MessageKeys.REQUESTS_PREVIOUS,
                MessageKeys.REQUESTS_NEXT, "/friend requests ");
    }

    private <T> @NotNull List<Component> page(@NotNull List<T> rows, int page, int pageSize, @NotNull ListKeys keys,
                                              @NotNull Function<T, Component> render) {
        if (rows.isEmpty()) {
            return List.of(message(keys.empty()));
        }
        int pages = Paging.pages(rows.size(), pageSize);
        if (page < 1 || page > pages) {
            return List.of(this.messages.messageFor(keys.noSuchPage(), MessageContainer.value("page", String.valueOf(page))));
        }
        List<Component> lines = new ArrayList<>();
        lines.add(this.messages.messageFor(keys.header(), MessageContainer.value("page", String.valueOf(page)),
                MessageContainer.value("pages", String.valueOf(pages))));
        Paging.slice(rows, page, pageSize).forEach(row -> lines.add(render.apply(row)));
        Component previous = page > 1
                ? message(keys.previous()).clickEvent(ClickEvent.runCommand(keys.command() + (page - 1)))
                : Component.empty();
        Component next = page < pages
                ? message(keys.next()).clickEvent(ClickEvent.runCommand(keys.command() + (page + 1)))
                : Component.empty();
        lines.add(this.messages.messageFor(keys.footer(), MessageContainer.markup("previous", previous),
                MessageContainer.markup("next", next)));
        return lines;
    }

    private @NotNull Component friendRow(@NotNull Friend friend, boolean online) {
        Component favourite = friend.favourite() ? message(MessageKeys.LIST_FAVOURITE_MARKER) : Component.empty();
        return this.messages.messageFor(online ? MessageKeys.LIST_ONLINE : MessageKeys.LIST_OFFLINE,
                MessageContainer.markup("favourite", favourite), name("friend", friend.name()),
                MessageContainer.markup("time", since(friend.lastSeen())));
    }

    /** A message with a {@code <player>} and clickable accept and deny; no buttons for an unknown name. */
    private @NotNull Component withButtons(@NotNull String key, @Nullable String playerName) {
        return this.messages.messageFor(key, name(PLAYER, playerName),
                MessageContainer.markup("accept", button(MessageKeys.REQUEST_ACCEPT_BUTTON, "accept", playerName)),
                MessageContainer.markup("deny", button(MessageKeys.REQUEST_DENY_BUTTON, "deny", playerName)));
    }

    /** A clickable button, or nothing when the name is unknown: the command needs a name. */
    private @NotNull Component button(@NotNull String key, @NotNull String subcommand, @Nullable String playerName) {
        if (playerName == null) {
            return Component.empty();
        }
        return message(key).clickEvent(ClickEvent.runCommand("/friend " + subcommand + " " + playerName));
    }
}
