# Friends: PlaceholderAPI and API events design

**Date:** 2026-11-08
**Status:** Agreed (the user asked for pieces 2 to 4 to proceed without a review stop)
**Scope:** piece 4 of 4.

## Goal

Give other plugins two integrations: PlaceholderAPI placeholders and Bukkit
events after each friendship change.

## Placeholders

Identifier `friends`:

| Placeholder | Value |
| --- | --- |
| `%friends_status%` | The player's status, or `placeholder.no-status` |
| `%friends_friendstotal%` | Number of friends |
| `%friends_friendsonline%` | Number of friends online now |
| `%friends_openrequests%` | Number of open requests |
| `%friends_invites%`, `%friends_notifies%`, `%friends_showlastseen%` | `true` or `false` |
| `%friends_lastseen%` | How long the player has been online (or was last online), as a duration |

Values come from the cached profile only, so a placeholder never does IO; a player without a
cached profile gets an empty string, and an unknown parameter gets null (PlaceholderAPI then
leaves the placeholder as typed). The rules live in `FriendPlaceholders`, which names no
PlaceholderAPI or Bukkit type; `FriendsExpansion` is the only class naming PlaceholderAPI and is
registered only when PlaceholderAPI is enabled. PlaceholderAPI is declared in `paper-plugin.yml`
like Namebook (`load: BEFORE`, `required: false`, `join-classpath: true`), and compiled against
`me.clip:placeholderapi:2.11.6` from `https://repo.helpch.at/releases`.

## Events

Six events in `api`, package `com.minecraftcitiesnetwork.friends.api.event`, each fired on the
main thread after the change is committed:

| Event | Fired after | Carries |
| --- | --- | --- |
| `FriendRequestSentEvent` | a request is stored | the `FriendRequest` |
| `FriendRequestAcceptedEvent` | an accept | accepter, sender |
| `FriendRequestDeniedEvent` | a deny | denier, sender |
| `FriendRemovedEvent` | a friendship ends | the player who ended it, the former friend |
| `FriendStatusChangedEvent` | a status is set or cleared | player, new status or null |
| `FriendSettingChangedEvent` | a setting changes | player, `Setting`, new value |

They report what happened; none is cancellable. A cancellable event would have to be asked
before the write, on the main thread, while the write runs on the database thread: doing that
would put a main-thread round trip inside every operation, and nothing on the server needs to
veto a friendship.

`api` gains `compileOnlyApi` on the Paper API for these classes, and `testRuntimeOnly` on it. This
is the case the project-setup skill names: the events must be in the module other plugins compile
against, and they cannot exist without Bukkit's `Event`. The rest of `api` stays Bukkit-free.

`core` stays Paper-free: `FriendService` takes a `FriendEvents` interface (in `core`) and calls it
after each commit; `BukkitFriendEvents` in the Paper module turns each call into the Bukkit event
and fires it on the main thread. A test fake records the calls.

## Testing

- `FriendEventsTest` (core, database): each operation reports once after a change and not at all
  when nothing changed (a refused request, a deny with no request).
- `FriendPlaceholdersTest`: every parameter, an uncached player, an unknown parameter.
- Live server, by hand: placeholders in `/papi parse me %friends_friendstotal%`, an event seen by
  a test listener.

## Known limitations

- **No cancellable events** (see above).
- **Favourite changes fire no event.**
- **Placeholders read the cache only**, so they are empty for a player who is not online.
