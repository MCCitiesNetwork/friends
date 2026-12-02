# Friends: commands and messages design

**Date:** 2026-11-08
**Status:** Agreed (the user asked for pieces 2 to 4 to proceed without a review stop)
**Scope:** piece 2 of 4. Builds on `2026-11-08-friends-core-design.md`.

## Goal

Give players chat features on top of the core: the `/friend` command,
English messages in an operator-editable `messages.yml`, join and leave notifications, and a
reload command.

## Commands

One Brigadier root, `/friend` with the alias `/friends`, registered through
`LifecycleEvents.COMMANDS` by `FriendCommand.create(...)`. No flags anywhere, so Brigadier is
used without asking (commands skill).

| Command | Does | Permission |
| --- | --- | --- |
| `/friend` or `/friend help` | Lists the commands | `friends.command.friend` |
| `/friend add <player>` | Sends a request | `friends.command.friend` |
| `/friend accept <player>` | Accepts a request | `friends.command.friend` |
| `/friend deny <player>` | Denies a request | `friends.command.friend` |
| `/friend remove <player>` | Ends a friendship | `friends.command.friend` |
| `/friend favourite <player>` | Toggles a favourite | `friends.command.friend` |
| `/friend list [page]` | Lists friends | `friends.command.friend` |
| `/friend requests [page]` | Lists open requests, with clickable accept and deny | `friends.command.friend` |
| `/friend status <text>` | Sets the status (greedy text) | `friends.command.friend` |
| `/friend removestatus` | Clears one's own status | `friends.command.friend` |
| `/friend removestatus <player>` | Clears another player's status | `friends.command.removestatus.others` |
| `/friend toggleinvites`, `togglenotifies`, `togglelastseen` | Flip a setting | `friends.command.friend` |
| `/friend reload` | Reloads `config.yml` and `messages.yml` | `friends.command.reload` |

`friends.command.friend` defaults to `true`, the other two to `op`. **One node for every player
subcommand**, not one per subcommand: nothing on the server needs
to grant them separately, and denying `friends.command.friend` still turns the whole command off.
Splitting it later is adding nodes, which breaks nothing.

`/f` (open the GUI) belongs to piece 3.

Suggestions: `add` suggests online players other than the sender; `remove` and `favourite`
suggest the sender's friends; `accept` and `deny` suggest the senders of their open requests.
Friend and request names come from the sender's cached profile, so suggesting does no IO.

### Handler flow

Every subcommand that names a player:

1. Replies `common.players-only` to a non-player sender.
2. Calls `FriendsApi.lookup(name)`. Empty → `common.never-joined` with the typed name.
3. The found UUID equal to the sender's → `common.not-yourself`.
4. Calls the operation, then `thenAcceptAsync(reply, mainThread)`: the reply and any message to
   the other player run on the main thread (threading skill).
5. Ends every chain with `exceptionally`, replying `common.error`. The service has already logged
   the cause.

The other player is told about accept (`accept.accepted-other`), deny (`deny.denied-other`),
remove (`remove.removed-other`) and a new request (`request.received`, with clickable accept and
deny), when they are online.

## Messages

`messages.yml` in MiniMessage, one key per sentence and per variant, the vocabulary header from
the localisation skill, and a `prefix`. Read through plugin-infrastructure's `MessageContainer`; `MessageKeys` holds one
constant per key, and `MessageKeysTest` checks both directions.

Loading: the operator's file is read, the bundled file is merged under it in memory
(`operator.mergeFrom(bundled)`, so the operator's wording wins and new keys still resolve), and
nothing is saved back.

All player-facing text, including list rows and the favourite marker, lives in the file. Runtime
values (names, statuses, counts, times) go in through `MessageContainer.value`. Click actions are
attached in Java. A name no source knows is shown as `common.unknown-name`.

`FriendReplies` turns every result case and listing into a `Component`, with an exhaustive
`switch` per result type. It names no Bukkit type: it takes a `Predicate<UUID>` for "is online"
and a `Clock`, so it is tested against the shipped file without a server.

### Lists

Friends are ordered favourites first, then online before offline, then by name ignoring case.
An online friend shows how long they have been online (their `lastSeen` is set at join); an
offline friend shows how long ago they left, or `time.hidden` when they hide it. Durations show
their largest whole unit (`3 days`, `1 hour`), with a key per unit and per singular and plural.
Pages are 1-based; a page past the end replies `list.no-such-page`. The footer carries clickable
previous and next arrows when those pages exist.

## Notifications

`FriendNotifier` (a listener) on join, once the profile is cached:

- tells each online friend whose own `notifyOnJoin` is on: `notify.joined`;
- tells the joiner how many friends are online (`join.online-friends-one`/`-many`) if at least
  `join-messages.online-friends-minimum`, and how many requests are open
  (`join.requests-one`/`-many`) if at least `join-messages.requests-minimum`.

On quit it tells online friends with `notifyOnJoin` on: `notify.left`. If the profile is not
cached at join (the pre-login load failed), the join messages are skipped; the retry in
`PlayerConnectionListener` still loads the profile.

## Configuration

`config.yml` gains, read into a new `ChatSettings` record in the Paper module:

```yaml
join-messages:
  # Tell a joining player how many friends are online when at least this many are.
  online-friends-minimum: 1
  # Tell a joining player about open friend requests when they have at least this many.
  requests-minimum: 1
pagination:
  friends-per-page: 8
  requests-per-page: 8
```

A count of zero is never announced, so a minimum of 0 behaves like 1; a page size of 0 or less
means 8. `ConfigFiles` gains
`node(fileName)`, so `config.yml` is read once into both `CoreSettings` and `ChatSettings`.

## Reload

`/friend reload` reads `config.yml` and `messages.yml` on the database executor, the plugin's
only pool, and swaps the settings references and reloads the `MessageContainer` only when every
file parsed. A failure keeps the old values and replies `reload.failed`. Database settings are
not reloadable.

## Conventions

`commands`, `localisation`, `configuration`, `threading`, `testing`, `code-style`.

## Testing

- `MessageKeysTest`: both directions, against the shipped file.
- `FriendRepliesTest`: one assertion per result case on the plain text of the reply, from the
  shipped file; list ordering, paging, hidden last-seen, unknown names, durations.
- `FriendNotifierTest`: who is told on join and quit, using recording audiences and a profile
  lookup function; the thresholds.
- `MessagesLoadingTest`: an operator file that rewords one message and omits another yields their
  wording for the first and the shipped wording for the second.
- `BundledConfigTest` extended for `ChatSettings`.
- Live server, by hand: every subcommand, suggestions, clickable buttons, notifications.

## Known limitations

- **One permission for all player subcommands** (see Commands).
- **Durations show one unit.** "1 day" covers 24 to 47 hours.
- **The online time is time since the last join on this server.**
- **No help pages or per-command usage messages beyond Brigadier's own.** `/friend` lists the
  commands; a malformed command gets Brigadier's standard error.
