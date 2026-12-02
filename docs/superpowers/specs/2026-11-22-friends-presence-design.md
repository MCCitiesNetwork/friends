# Friends: presence filters design

**Date:** 2026-11-22
**Status:** Agreed (the user chose "a hook in Friends plus an adapter in Vanish" over Friends
reading Vanish's API itself)
**Scope:** the hook only. The Vanish side is specified in the Vanish repository,
`docs/superpowers/specs/2026-11-22-friends-adapter-design.md`.

## Goal

Let another plugin hide an online player from some of their friends, so that Friends never tells
a player that a friend is online when the server hides that friend from them. Vanish is the first
user: a vanished staff member must look offline to every friend who cannot see them.

Friends learns nothing about Vanish. It gets a filter to ask and two calls to receive.

## What leaked

| Place | Leak |
| --- | --- |
| Join and leave notices | Sent to every online friend |
| `/friend list`, the main menu and its sort order | Showed the friend as online |
| `%friends_friendsonline%` and the "N friends are online" join line | Counted the friend |
| Last seen | Set at every join and quit, so an "offline" friend read "offline for 5 seconds" |

## API (`api` module, version 1.1.0)

```java
public interface PresenceFilter {
    boolean isHidden(@NotNull UUID player);
    boolean canSee(@NotNull UUID viewer, @NotNull UUID target);
}
```

`FriendsApi` gains:

| Method | Does |
| --- | --- |
| `addPresenceFilter(filter)`, `removePresenceFilter(filter)` | Registers and removes a filter. A plugin removes its filter before it is disabled |
| `announceJoined(player, recipients)` | The player has become visible. Sets their last-seen time to now and sends the "is now online" notice to the online friends `recipients` accepts |
| `announceLeft(player, recipients)` | The same for becoming hidden, with the "is now offline" notice |

Both methods of a filter are called from any thread and must not block. `isHidden` is asked once
per session, at join. `canSee` is asked whenever something is shown, and last at
`PlayerQuitEvent`, priority `MONITOR`, to choose who hears of the quit: a filter keeps answering
for a quitting player until then. With several filters, a
player is hidden when any filter hides them, and a viewer sees a target only when every filter
agrees. `recipients` is tested on the main thread; a caller that wants no notice passes
`viewer -> false` and still gets the last-seen change.

Adding methods to `FriendsApi` breaks no caller, because only Friends implements it: a minor
version, 1.1.0.

## Rules

A friend is **online to a viewer** when the server has them online and every filter lets the
viewer see them. That one rule (`Visibility` in the Paper module, built once in `FriendsPlugin`
from the online players and `Presence.canSee`) replaces every plain "is online" check: the list,
the menu and its sort, the placeholder, the join count, and the recipients of join and leave
notices. A list or menu works out its visible friends once (`FriendActions.onlineFriends`), not
at every comparison of its sort.

**Last seen** is only written for a session the player's friends could see. `FriendService`
remembers those sessions itself (`visibleSessions`) and does not ask the filters when a player
leaves. By then a filter may have forgotten the player, and at shutdown it is gone: the hiding
plugin depends on Friends, so it is disabled first and has removed its filter before Friends
unloads everyone.

- `FriendService.load` no longer sets it for a player who already has a row. It runs at
  pre-login, before any plugin can know whether the player will be hidden.
- `PlayerConnectionListener` calls the new `FriendService.arrived` at `PlayerJoinEvent`, priority
  `NORMAL`. `arrived` asks the filters then, on the calling thread, and marks the session visible
  unless one hides the player. A filter therefore has to know by priority `LOW`. For players
  already online when Friends is enabled, `FriendsPlugin` calls `arrived` one tick later: the
  hiding plugin depends on Friends, so it registers its filter only after Friends is enabled.
- `announceJoined` and `announceLeft` write it, because to the friends who could not see the
  player those moments are the join and the quit. They mark the session visible and hidden.
- `unload` and `unloadAll` write it only for a visible session.

Why not keep writing it and show hidden friends an older value: the older value is gone once
written, and keeping a second column for it would need a migration for one integration.

## Types and files

| File | Change |
| --- | --- |
| `api/.../PresenceFilter.java` | New |
| `api/.../FriendsApi.java` | Four methods |
| `core/.../friend/Presence.java` | New. The registered filters, thread-safe |
| `core/.../friend/PresenceNotices.java` | New port, like `FriendEvents`: the Paper module sends the notices |
| `core/.../friend/FriendService.java` | `arrived`, the two announce methods, the last-seen rules |
| `paper/.../player/Visibility.java` | New. The one "online to this viewer" rule |
| `paper/.../player/FriendNotifier.java` | Uses `Visibility`; `announce` sends the API's notices, which `FriendsPlugin` hands to the main thread |
| `paper/.../player/PlayerConnectionListener.java` | Calls `arrived` |
| `paper/.../action/FriendActions.java` | `onlineFriends(viewer)` |
| `paper/.../placeholder/FriendPlaceholders.java` | Takes `Visibility` |
| `paper/.../command/FriendCommand.java`, `gui/Menus.java`, `FriendsPlugin.java` | Pass the viewer |

Conventions: `threading` (filters are read on the main thread and on PlaceholderAPI's threads;
notices are sent on the main thread) and `testing`. No config, message,
command, permission or database change.

## Error handling

A filter that throws is the registering plugin's bug and is not caught: hiding the failure would
either leak a player or hide everyone. The announce methods' futures fail only when the database
does, like the rest of the API.

## Testing

- `PresenceTest` (core): no filter, one filter, two filters disagreeing.
- `PresenceRulesTest` (core): a load keeps the stored last-seen time; `arrived` sets it; an
  unload writes it only for a visible session, also when no filter is registered any more;
  `announceLeft` and `announceJoined` set it, switch the session and reach the notices port.
- `FriendNotifierTest` (paper): a hidden joiner is announced only to friends who can see them;
  a hidden friend is not counted for the joiner; the announce calls reach only `recipients`.
- `FriendPlaceholdersTest`: the viewer is passed through. `FriendActionsTest`: `onlineFriends`
  keeps only the friends the viewer may see.
- The end-to-end proof is Vanish's live test, which runs the two plugins together.

## Known limitations

- A hidden player's own "online for" time, and what friends who can see them read, counts from
  the last time they were visible, not from when they joined: the price of not writing last seen
  for a hidden session.
- A player's very first join always writes last seen, since the row needs a value. A staff member
  who is hidden on their first ever join has no friends yet.
- `FriendsApi.cached` returns a profile for every online player, hidden or not. Another plugin
  can read the online list anyway; the filter's documentation warns against showing it to players.
- A hidden friend's head in the menu shows its skin at once, where a truly offline friend's
  arrives after a lookup when it is not cached. Closing that tell means passing the viewer into
  every head; not done.
- The name suggestions of `/friend add` list every online player. Hiding names from suggestions
  is the hiding plugin's job; Vanish filters them already.
