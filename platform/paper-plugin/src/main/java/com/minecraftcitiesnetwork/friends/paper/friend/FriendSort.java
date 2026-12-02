package com.minecraftcitiesnetwork.friends.paper.friend;

import com.minecraftcitiesnetwork.friends.api.Friend;
import java.time.Instant;
import java.util.Comparator;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;

/** The orders friends can be listed in, in chat and in the menus. Every order ends on the UUID, so it is stable. */
public enum FriendSort {
    /** Favourites first, then online friends, then by name. */
    FAVOURITES,
    ALPHABETICAL,
    /** Online friends first, then the most recently seen; a hidden time comes last. */
    LAST_SEEN,
    /** The longest friendships first. */
    FRIENDS_SINCE;

    public @NotNull FriendSort next() {
        FriendSort[] orders = values();
        return orders[(ordinal() + 1) % orders.length];
    }

    public @NotNull Comparator<Friend> comparator(@NotNull Predicate<UUID> online, boolean reversed) {
        Comparator<Friend> byName = Comparator.comparing(
                friend -> friend.name() == null ? "￿" : friend.name().toLowerCase(Locale.ROOT));
        Comparator<Friend> order = switch (this) {
            case FAVOURITES -> Comparator.comparing((Friend friend) -> !friend.favourite())
                    .thenComparing(friend -> !online.test(friend.uuid()))
                    .thenComparing(byName);
            case ALPHABETICAL -> byName;
            case LAST_SEEN -> Comparator.comparing((Friend friend) -> !online.test(friend.uuid()))
                    .thenComparing(Friend::lastSeen, Comparator.nullsLast(Comparator.<Instant>reverseOrder()));
            case FRIENDS_SINCE -> Comparator.comparing(Friend::since);
        };
        Comparator<Friend> stable = order.thenComparing(Friend::uuid);
        return reversed ? stable.reversed() : stable;
    }
}
