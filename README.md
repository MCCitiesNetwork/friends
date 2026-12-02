# Friends

A Paper plugin for friend lists. Players send and accept friend requests, mark favourites, set a
short status, and get a message when a friend joins or leaves. Other plugins can read and change
all of it through an API.

Requires Paper 26.3, Java 25 and MariaDB 10.7 or later.

## Install

1. Put `friends-paper-<version>.jar` from the
   [releases](https://github.com/MCCitiesNetwork/friends/releases) in `plugins/`.
2. Start the server once to create `plugins/Friends/`. Friends will log that it could not open
   the database and disable itself; that is expected.
3. Fill in `plugins/Friends/database.yml`:

   ```yaml
   url: "mariadb://localhost:3306/friends"
   username: "friends"
   password: ""
   ```

4. Restart. Friends creates its tables on start and upgrades them on later versions.

Optional plugins, used when present:

- **Nexo**: the menus have custom artwork. Friends adds its resource pack to the pack Nexo builds.
  Without Nexo the menus still work but look like plain chests.
- **PlaceholderAPI**: the `%friends_*%` placeholders below.
- **Namebook**: player names. Without it, names come from the server's user cache, which forgets
  players who have not been on for a while. Those players show a placeholder name and cannot be
  added by name.

## Commands

| Command | What it does |
| --- | --- |
| `/friend add <player>` | Send a friend request |
| `/friend accept <player>` / `deny <player>` | Answer a request |
| `/friend remove <player>` | End a friendship, for both players |
| `/friend favourite <player>` | Mark or unmark a favourite |
| `/friend list [page]` | Your friends |
| `/friend requests [page]` | Requests sent to you |
| `/friend status <text>` | Set your status |
| `/friend removestatus [player]` | Clear your status, or someone else's |
| `/friend toggleinvites` | Allow or block friend requests |
| `/friend togglenotifies` | Turn join and leave messages on or off |
| `/friend togglelastseen` | Show or hide when you were last online |
| `/friend reload` | Reload `config.yml` and `messages.yml` |
| `/f`, `/f requests`, `/f settings` | Open the menus |

`/friends` works too.

| Permission | Default | Allows |
| --- | --- | --- |
| `friends.command.friend` | everyone | Every `/friend` subcommand except the two below |
| `friends.command.menu` | everyone | `/f` |
| `friends.command.removestatus.others` | op | `/friend removestatus <player>` |
| `friends.command.reload` | op | `/friend reload` |

## Configuration

- `config.yml`: the settings new players start with, the longest allowed status, when to show
  the join summary, and page sizes. Each key is commented.
- `messages.yml`: every message players see, in
  [MiniMessage](https://docs.advntr.dev/minimessage/format.html).

`/friend reload` reloads both files. A change to `database.yml` needs a restart.

## Placeholders

Values are for the player viewing them. They are empty while that player is offline.

| Placeholder | Value |
| --- | --- |
| `%friends_status%` | The player's status |
| `%friends_friendstotal%` | Number of friends |
| `%friends_friendsonline%` | Number of friends online |
| `%friends_openrequests%` | Number of requests waiting |
| `%friends_invites%` | `true` if they accept requests |
| `%friends_notifies%` | `true` if they get join and leave messages |
| `%friends_showlastseen%` | `true` if they show their last-seen time |
| `%friends_lastseen%` | How long they have been online |

## API

```kotlin
repositories {
    maven("https://maven.minecraftcitiesnetwork.com/releases")
}

dependencies {
    compileOnly("com.minecraftcitiesnetwork:friends-api:1.1.1")
}
```

Add `Friends` to your `paper-plugin.yml` dependencies, then get the API from the services manager:

```java
FriendsApi friends = getServer().getServicesManager().load(FriendsApi.class);

friends.sendRequest(sender, target).thenAccept(result -> {
    switch (result) {
        case SendRequestResult.Sent sent -> { /* request created */ }
        case SendRequestResult.TargetBlocksRequests blocked -> { /* target turned requests off */ }
        default -> { /* already friends, already asked, and so on */ }
    }
});
```

Read this before using it:

- Methods that return a `CompletableFuture` run on Friends' database thread, one at a time, and
  complete there. Go back to the main thread before you touch Bukkit.
- A future fails only when the database fails. Every outcome a player can cause, such as sending
  a request to someone who blocks them, is a case of the sealed result type.
- `cached(uuid)` returns an online player's profile without reading the database. It is safe to
  call on the main thread.

Events in `com.minecraftcitiesnetwork.friends.api.event` fire on the main thread after a change is
saved. They cannot be cancelled.

- `FriendRequestSentEvent`
- `FriendRequestAcceptedEvent`
- `FriendRequestDeniedEvent`
- `FriendRemovedEvent`
- `FriendStatusChangedEvent`
- `FriendSettingChangedEvent`

A vanish plugin can hide online players from their friends with a `PresenceFilter`
(`addPresenceFilter`). Hidden players count as offline to those friends in lists, menus,
placeholders and join messages. Call `announceJoined` or `announceLeft` when a player is hidden
or shown, so their friends get the online or offline message.

## Building

```sh
./gradlew build
```

The jar ends up in `platform/paper-plugin/build/libs/`. The database tests start MariaDB in
Docker, so `build` fails without a running Docker daemon.

To try it on a local server:

```sh
docker compose -f compose.dev.yml up -d --wait
./gradlew :platform:paper-plugin:runServer
```

Then set `url` in `platform/paper-plugin/run/plugins/Friends/database.yml` to
`mariadb://localhost:3308/friends`, with user and password `friends`.

## Licence

[MIT](LICENSE)
