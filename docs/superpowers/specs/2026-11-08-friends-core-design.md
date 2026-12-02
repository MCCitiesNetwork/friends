# Friends: core rewrite design

**Date:** 2026-11-08
**Status:** Draft, awaiting review
**Scope:** piece 1 of 4 of the Paper plugin `Friends`

## Goal

Build a Paper plugin named `Friends` for friends, friend requests, favourites and statuses,
built to the paper plugin playbook. This first piece delivers the build, the storage, the friends rules and the
public API. A server running it creates its schema, records every player who joins, and other
plugins can read and change friendships through the API. Players get no commands until piece 2.

The plugin as a whole is four pieces, each with its own spec:

1. **Core** (this spec): scaffold, MariaDB storage and migrations, friends rules, `api` module,
   and player names through Namebook.
2. **Commands and messages**: `/friend`, `/f`, `messages.yml`, join and leave notifications,
   `/friend reload`.
3. **GUI**: the menus, the bundled resource pack and the Nexo hook.
4. **Integrations**: PlaceholderAPI placeholders (`%friends_*%`) and the API's events.

## Decisions taken with the user

| Question | Answer |
| --- | --- |
| Group id | `com.minecraftcitiesnetwork` |
| Author | `Technofied` |
| Project shape | Multi-module, because the plugin offers a public API |
| Plugin name | `Friends` (data folder `plugins/Friends`) |
| Database | MariaDB, which is what production runs |
| Placeholder prefix | `%friends_*%` (piece 4) |
| Player names | From Namebook, an optional dependency; it is installed on production |

Out of scope: SQLite, LuckPerms prefixes, languages other than English, ItemsAdder, and a
vanilla (no resource pack) GUI mode.

## Architecture

### Modules

| Module | Holds | Depends on |
| --- | --- | --- |
| `api` | `FriendsApi`, the records it returns, the sealed result types | nothing from Paper |
| `core` | The friends rules (`FriendService`), the cache, the `PlayerNames` interface, MyBatis mappers, entities, migrations, settings records | `api`, MyBatis, plugin-infrastructure |
| `platform:paper-plugin` | `FriendsPlugin`, listeners, config loading, wiring, the service registration, both `PlayerNames` implementations | `core`, Paper API, `namebook-api` (`compileOnly`) |

Java package root: `com.minecraftcitiesnetwork.friends`, with `.api`, `.core` and `.paper`
below it. The build follows the playbook scaffold: Gradle Kotlin DSL, a `buildSrc` convention
plugin `friends-conventions`, a relocation convention `friends-shared-relocation` that moves
every shaded library under `com.minecraftcitiesnetwork.friends.libraries`, a version catalog,
Checkstyle and `.editorconfig`, `run-paper` for `runServer`, Java 25 and the Paper 26.3 API.
`namebook-api` (`com.minecraftcitiesnetwork:namebook-api:1.0.0-SNAPSHOT`) comes from
`https://maven.minecraftcitiesnetwork.com/snapshots` and is never shaded.

`api` and `core` get no Paper dependency, so the compiler rejects a Bukkit import in them and
their tests run without a server.

**`core` depends on plugin-infrastructure for `SchemaMigrator`.** The database skill raises a
concern that the library pulls in Paper. Checked against `/Users/jerek/GitHub/plugin-infrastructure`:
`SchemaMigrator` and `MigrationStep` import only `java.*`, `javax.sql` and JetBrains annotations,
and the library declares Paper as `compileOnly`, so it adds no Paper classes to `core`'s classpath.
Using the library avoids keeping a second copy of the migrator. If a later version of the library
makes `SchemaMigrator` touch Paper, this reasoning no longer holds and `core` would need its own.

### Descriptor

`paper-plugin.yml` with `name: Friends`, `main: com.minecraftcitiesnetwork.friends.paper.FriendsPlugin`,
`api-version: '26.3'`, `author: Technofied`, and the version expanded from `gradle.properties`.
It declares one dependency in this piece:

```yaml
dependencies:
  server:
    Namebook:
      load: BEFORE
      required: false
      join-classpath: true
```

Pieces 3 and 4 add Nexo and PlaceholderAPI the same way. This piece declares no permissions.

### Data flow

```
AsyncPlayerPreLoginEvent ──► FriendService.load(uuid)  ──► cache (online players)
                               (blocking, allowed here)
API call ──► FriendService ──► db executor (one thread) ──► MyBatis ──► MariaDB
                                    │
                                    ├─► PlayerNames.namesOf(friend and requester UUIDs)
                                    └─► after commit: replace the cached snapshots it changed
PlayerQuitEvent ──► FriendService.unload(uuid) (writes lastSeen, then evicts)
```

**One database thread.** Every read and write goes through a single-thread executor. Each
operation therefore sees the result of the one before it: two players accepting each other's
requests at the same moment, or a remove racing an accept, cannot interleave. A friends plugin
does a handful of queries per player action, so one thread has ample headroom. If a server ever
saturates it, the fix is to keep per-player ordering while adding threads, not to drop ordering.

**The cache holds immutable snapshots.** `FriendCache` maps a UUID to a `FriendProfile` record
in a `ConcurrentHashMap`. The database thread swaps in a whole new record after each commit; the
main thread (GUI, placeholders) only ever reads a complete record. Only online players are
cached. An operation on an offline player reads them from the database.

## Player names

Friends stores UUIDs only. Every name it shows or accepts goes through one interface in `core`:

```java
public interface PlayerNames {

    /** Every requested UUID is a key; the value is empty when no source knows the name. */
    @NotNull Map<UUID, Optional<String>> namesOf(@NotNull Collection<UUID> players);

    /** The UUID of the player who currently holds this name, ignoring case, or empty. */
    @NotNull Optional<UUID> uuidOf(@NotNull String name);
}
```

The methods block. They are only called on Friends' database thread, which keeps the one-thread
ordering: an operation resolves its names and does its writes in one task, with nothing from
another thread in between.

Two implementations live in `platform:paper-plugin`:

- **`NamebookNames`**, the only class that names Namebook's types. It calls Namebook's
  `namesOf` and `uuidOf` and waits on the future, with a 5-second timeout that counts as
  "unknown". Namebook's futures never complete exceptionally and complete on Namebook's own
  thread, so waiting from Friends' database thread is safe. A profile load makes one `namesOf`
  call for all its friends and requesters, which is at most one database round trip in Namebook.
- **`ServerCacheNames`**, the fallback. It reads Paper's user cache only, the way Namebook's own
  `ServerCacheSource` does: `server.createProfile(uuid).completeFromCache()` for a name, and
  `server.createProfile(name).completeFromCache(false, true)` for a UUID. It never uses
  `OfflinePlayer`, which on Paper 26.3 loads the player data file from disk for a player missing
  from the cache, and never calls Mojang.

`FriendsPlugin` picks one at enable, as Namebook's README prescribes: if
`getPluginManager().getPlugin("Namebook")` is present, it calls `NamebookNames.find(servicesManager)`
inside a `catch (LinkageError)`; if that gives nothing, it logs a warning and uses
`ServerCacheNames`. The choice is logged at INFO.

**Why optional, and why not keep a `name` column as the fallback.** The user wants Namebook
optional. A `name` column would duplicate what Namebook does, go stale on renames, and need its
own rules for two accounts sharing a name; the server's user cache is good enough as a fallback
for a setup Friends does not run on in production. The cost is in Known limitations.

## Storage

### Schema (`V1__create_tables.sql`)

```sql
CREATE TABLE IF NOT EXISTS FriendsPlayer (
    playerUuid UUID NOT NULL,
    allowRequests BOOLEAN NOT NULL,
    notifyOnJoin BOOLEAN NOT NULL,
    showLastSeen BOOLEAN NOT NULL,
    lastSeen DATETIME NOT NULL,
    status VARCHAR(64) NULL,
    PRIMARY KEY (playerUuid)
);

CREATE TABLE IF NOT EXISTS Friendship (
    playerUuid UUID NOT NULL,
    friendUuid UUID NOT NULL,
    favourite BOOLEAN NOT NULL,
    createdTime DATETIME NOT NULL,
    PRIMARY KEY (playerUuid, friendUuid),
    FOREIGN KEY (playerUuid) REFERENCES FriendsPlayer (playerUuid) ON DELETE CASCADE,
    FOREIGN KEY (friendUuid) REFERENCES FriendsPlayer (playerUuid) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS FriendRequest (
    senderUuid UUID NOT NULL,
    targetUuid UUID NOT NULL,
    createdTime DATETIME NOT NULL,
    PRIMARY KEY (senderUuid, targetUuid),
    FOREIGN KEY (senderUuid) REFERENCES FriendsPlayer (playerUuid) ON DELETE CASCADE,
    FOREIGN KEY (targetUuid) REFERENCES FriendsPlayer (playerUuid) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_friend_request_target ON FriendRequest (targetUuid);
```

- **`FriendsPlayer`, not `Player`.** The database may be shared with other plugins, and
  `Player` is the table name most likely to clash.
- **A row in `FriendsPlayer` means the player has joined a server running Friends.** It holds
  their settings. A player without a row cannot be sent a request, because their settings are
  unknown, so the reply is "not on the network".
- **Two `Friendship` rows per friendship**, one per direction. `favourite` belongs to one side
  of the friendship, so each side needs its own row. Listing a player's friends is then one
  indexed lookup on the primary key. Both rows are written and deleted in one transaction, so a
  friendship never exists in one direction only.
- **No names.** See Player names.
- **`status` is `NULL` when unset**, never an empty string.
- **Native `UUID` columns need MariaDB 10.7 or later.** Tests pin `mariadb:11.7`.
- The version table is `friends_schema_version`, maintained by `FriendsSchemaMigrator`, a
  subclass of plugin-infrastructure's `SchemaMigrator` with one step registered:
  `new MigrationStep(1, "create tables", "V1__create_tables.sql")`.

### Mappers

Each mapper is a neutral interface in `core` plus a `Maria…` sub-interface holding the SQL, as
the database skill prescribes. Entities are records.

| Neutral mapper | Methods |
| --- | --- |
| `PlayerMapper` | `insert(PlayerEntity)`, `selectByUuid(UUID)`, `updateLastSeen(UUID, Instant)`, `updateSettings(UUID, boolean, boolean, boolean)`, `updateStatus(UUID, @Nullable String)` |
| `FriendshipMapper` | `insert(FriendshipEntity)`, `selectByPlayer(UUID)` (joined to the friend's `lastSeen`, `showLastSeen` and `status`), `delete(UUID, UUID)`, `updateFavourite(UUID, UUID, boolean)` |
| `FriendRequestMapper` | `insert(FriendRequestEntity)`, `selectByTarget(UUID)`, `exists(UUID sender, UUID target)`, `delete(UUID sender, UUID target)` |

`FriendsDatabase` builds a MyBatis `PooledDataSource` (driver `org.mariadb.jdbc.Driver`, ping
enabled), registers `UUIDAsBin16Handler` before any `addMapper`, and hands out
`SqlSessionWrapper`s (`MariaSqlSession`). Multi-statement writes use a non-autocommit session and
call `commit()`; single statements and reads use `openSession(true)`.

## The friends rules (`core`)

`FriendService` implements `FriendsApi`. It takes its collaborators as constructor parameters:
`FriendsDatabase`, `FriendCache`, `PlayerNames`, the database `Executor`, a `Clock`, the
`AtomicReference<CoreSettings>` (read with `get()` at each use, so a reload reaches it) and a
`Logger`. It never touches Bukkit.

| Operation | Checks, in this order | Writes |
| --- | --- | --- |
| `sendRequest(sender, target)` | `Self` if the same UUID; `NotFound` naming whichever of the two has no row (target first); `AlreadyFriends`; `AlreadyRequested` (sender → target exists); `TheyRequestedYou` (target → sender exists); `TargetBlocksRequests` (`allowRequests` false) | Insert `FriendRequest` |
| `accept(accepter, sender)` | `NoRequest` if there is no sender → accepter request | Delete the request and the reverse one if it exists, insert both `Friendship` rows, in one transaction |
| `deny(denier, sender)` | `NoRequest` | Delete the request |
| `remove(player, friend)` | `NotFriends` | Delete both rows in one transaction |
| `toggleFavourite(player, friend)` | `NotFriends` | Flip `favourite` on the player's row only |
| `setStatus(player, status)` | `TooLong` if longer than `statusMaxLength` | Update `status`; `null` or blank clears it |
| `setSetting(player, setting, value)` | none | Update the one column |
| `load(uuid, loginName)` | none | Insert the player with the default settings if new; set `lastSeen` to now; cache the profile, named with the login name when no name source knows the player yet |
| `unload(uuid)` | none | Set `lastSeen` to now; evict from the cache |

`setStatus` and `setSetting` on a player with no row change nothing; nothing can see a player
who has never joined, so there is no one to tell.

`TheyRequestedYou`: adding someone who has already sent you a request
does not accept it. The player is told to accept instead (piece 2's message). This keeps
"send" and "accept" as two separate, deliberate acts.

Building a `FriendProfile` reads the player's row, friendships and incoming requests, then makes
one `PlayerNames.namesOf` call for the player, every friend and every requester.

After each committed write, `FriendService` rebuilds and replaces the cached profile of every
player the write affected who is cached. An accept, for instance, refreshes both players. A
change to a player's status, settings or `lastSeen` (including `load` and `unload`) also
refreshes their cached friends, because each friend's profile shows those values.

Times are taken from the `Clock` truncated to whole seconds, because a `DATETIME` column keeps
no fractions; the record a call returns then equals what a later read gives.

### Results

Every outcome a player can cause is a case of a sealed interface in `api`, never an exception.
A broken database is the only exception: the future completes exceptionally, the service logs it
at SEVERE, and the caller maps it to its `Failed` reply.

```java
public sealed interface SendRequestResult {
    record Sent(FriendRequest request) implements SendRequestResult {}
    record Self() implements SendRequestResult {}
    record NotFound(UUID target) implements SendRequestResult {}
    record AlreadyFriends(UUID target) implements SendRequestResult {}
    record AlreadyRequested(UUID target) implements SendRequestResult {}
    record TheyRequestedYou(UUID target) implements SendRequestResult {}
    record TargetBlocksRequests(UUID target) implements SendRequestResult {}
}
```

The other operations follow the same shape: `AcceptResult` (`Accepted`, `NoRequest`),
`DenyResult` (`Denied`, `NoRequest`), `RemoveResult` (`Removed`, `NotFriends`),
`FavouriteResult` (`Favourited`, `Unfavourited`, `NotFriends`), `StatusResult` (`Set`,
`Cleared`, `TooLong`).

## Public API (`api`)

```java
public interface FriendsApi {

    /** The cached profile of an online player. No IO, safe on the main thread. */
    @NotNull Optional<FriendProfile> cached(@NotNull UUID player);

    /** Empty when the player has never joined a server running Friends. */
    @NotNull CompletableFuture<Optional<FriendProfile>> lookup(@NotNull UUID player);

    /**
     * The player who currently holds this name, ignoring case. Empty when no name source knows
     * the name, or when that player has never joined a server running Friends.
     */
    @NotNull CompletableFuture<Optional<FriendProfile>> lookup(@NotNull String name);

    @NotNull CompletableFuture<SendRequestResult> sendRequest(@NotNull UUID sender, @NotNull UUID target);

    @NotNull CompletableFuture<AcceptResult> accept(@NotNull UUID accepter, @NotNull UUID sender);

    @NotNull CompletableFuture<DenyResult> deny(@NotNull UUID denier, @NotNull UUID sender);

    @NotNull CompletableFuture<RemoveResult> remove(@NotNull UUID player, @NotNull UUID friend);

    @NotNull CompletableFuture<FavouriteResult> toggleFavourite(@NotNull UUID player, @NotNull UUID friend);

    @NotNull CompletableFuture<StatusResult> setStatus(@NotNull UUID player, @Nullable String status);

    @NotNull CompletableFuture<Void> setSetting(@NotNull UUID player, @NotNull Setting setting, boolean value);
}
```

```java
public record FriendProfile(UUID uuid, @Nullable String name, PlayerSettings settings,
                            Instant lastSeen, @Nullable String status, List<Friend> friends,
                            List<FriendRequest> incomingRequests) {}

public record PlayerSettings(boolean allowRequests, boolean notifyOnJoin, boolean showLastSeen) {}

public record Friend(UUID uuid, @Nullable String name, boolean favourite, Instant since,
                     @Nullable Instant lastSeen, @Nullable String status) {}

public record FriendRequest(UUID sender, @Nullable String senderName, UUID target, Instant sentAt) {}

public enum Setting { ALLOW_REQUESTS, NOTIFY_ON_JOIN, SHOW_LAST_SEEN }
```

- **Operations take UUIDs, not names.** Other plugins hold UUIDs. Piece 2's commands turn a name
  into a profile with `lookup(String)` and then call the operation. Both run on the database
  thread in order, and the operation re-checks its own conditions, so a change in between gives
  a correct result case rather than a corrupt row.
- **A name is `null` when no name source knows it.** Piece 2 shows a placeholder from
  `messages.yml` in its place. For an online player Namebook always knows the name, since it
  records joins.
- **`Friend.lastSeen` is `null` when that friend hides it** (`showLastSeen` false). The rule
  lives in one place, the service, not in every caller.
- Lists in the records are unmodifiable copies.
- `FriendsPlugin` registers the service with Bukkit's `ServicesManager` under `FriendsApi`.
  Callers fetch it with `getServer().getServicesManager().load(FriendsApi.class)`.
- Events (request sent, accepted, denied, friend removed, status and setting changed) are
  piece 4. They need Bukkit's `Event` class, so piece 4 decides whether they live in `api` with a
  Paper dependency or in the platform module.

## Configuration

Two files, each read into a Configurate `@ConfigSerializable` record and held in an
`AtomicReference`. The plugin copies a missing file from the jar and never writes over an
operator's file. A reference copy of each sits in `plugins/Friends/defaults/`, rewritten on
every start.

Keys are kebab-case and every record component names its key with `@Setting`, as the
configuration skill requires.

`database.yml` → `DatabaseSettings(String url, String username, String password)`

```yaml
# The JDBC URL without the "jdbc:" prefix.
url: "mariadb://localhost:3306/friends"
username: "friends"
password: ""
```

Database settings are read once at enable and are not reloadable. There is no pool size: the one
database thread uses one connection at a time. `FriendsDatabase` adds `connectTimeout=5000`,
`socketTimeout=10000` and `connectionTimeZone=LOCAL&forceConnectionTimeZoneToSession=true` to the
URL unless the operator's URL already sets them, as Namebook does: a vanished database host then
fails a call in seconds instead of holding the thread forever, and a `DATETIME` means the same
instant in Java and in SQL.

`config.yml` → `CoreSettings(DefaultPlayerSettings defaultSettings, int statusMaxLength)`

```yaml
# The settings a player starts with when they first join.
default-settings:
  allow-requests: true
  notify-on-join: true
  show-last-seen: true
# The longest status a player may set, in characters, from 1 to 64.
# The database column holds at most 64, so a larger number is treated as 64.
status-max-length: 64
```

`CoreSettings` clamps `statusMaxLength` into 1 to 64 in its compact constructor; 0 (the key
missing) means 64. `DefaultPlayerSettings` is a `core` record with the three booleans and a
`toPlayerSettings()` method, so the `api` record carries no Configurate annotations. Piece 2 adds the join message thresholds, page sizes and date format to this file, and the
reload command.

## Startup and shutdown

`onEnable`, in order:

1. Load `database.yml` and `config.yml`. A file that does not parse logs at SEVERE and disables
   the plugin.
2. Build `FriendsDatabase` and run `FriendsSchemaMigrator`. A connection or migration failure
   logs at SEVERE and disables the plugin before anything reads the database.
3. Create the single-thread database executor, with the plugin class loader as each thread's
   context class loader.
4. Pick the `PlayerNames` implementation (see Player names).
5. Build `FriendService`, register it as `FriendsApi`, register the listeners.
6. Load every player already online (after `/reload` or a plugin manager restart) on the
   database executor.

`PlayerConnectionListener` drives the cache:

- **`AsyncPlayerPreLoginEvent` at `MONITOR` priority**, only when the login result is still
  `ALLOWED`, calls `load` and waits up to 10 seconds. Running last means a ban or whitelist
  plugin has already had its say, so a refused player is never loaded. If the load fails or
  times out, the player is let in and the error is logged: refusing entry would make a database
  outage lock everyone out of the server.
- **`PlayerJoinEvent`** calls `load` again if the player has no cached profile, so a failed
  pre-login load is retried once the player is in.
- **`PlayerConnectionCloseEvent`** (Paper) calls `unload`. It fires for every connection that
  passed pre-login, including one refused later in the login, so no profile is left behind for
  a player who never got in.

`onDisable`: queue `unload` for every cached player, then `shutdown` the executor so the queue
drains, `awaitTermination` for 10 seconds (SEVERE and `shutdownNow` if it times out), then close
the pool.

## Conventions that apply

| Area | Skill |
| --- | --- |
| Build, modules, descriptor | `project-setup` |
| Tables, mappers, migrations, sessions | `database` |
| `database.yml`, `config.yml` | `configuration` |
| The database executor, pre-login loading, waiting on Namebook | `threading` |
| Tests | `testing` |
| Every class | `code-style` |

`localisation` and `commands` do not apply yet: this piece sends no text to players and adds no
commands.

## Error handling

- Business outcomes are sealed result cases (above).
- A database failure completes the future exceptionally. `FriendService` logs it at SEVERE with
  the operation and the UUIDs involved. The cache is left as it was, since nothing committed.
- A name source that fails or times out counts as "unknown" for that name. It never fails the
  operation.
- A failure during `load` at pre-login lets the player in; the load is retried at join (above).
- Startup failures disable the plugin with a SEVERE log naming the file or the database URL
  (never the password). Namebook being absent or broken is a warning, not a failure.

## Testing

- **Unit (`api`, `core`):** the records copy their lists; `PlayerSettings.with`; `FriendCache`
  snapshot replacement; `CoreSettings` clamping; the JDBC URL parameters.
- **Database integration (`core`), Testcontainers on `mariadb:11.7`:** the migration applies to
  an empty database and records version 1; every mapper method; every `FriendService` operation
  and every result case in the table above, using `Runnable::run` as the executor, a fixed
  `Clock` and a `FakePlayerNames` backed by a map; an accept writes both `Friendship` rows and
  deletes both requests; a remove deletes both rows; a profile load asks `PlayerNames` once for
  all its UUIDs; an unknown name leaves `name` null; a friend with `showLastSeen` off has a null
  `lastSeen`; a status change refreshes a cached friend's profile. These tests need Docker and fail without it.
- **Unit (`platform:paper-plugin`):** `NamebookNames` against a fake `Namebook` that returns
  completed futures, including one that never completes (gives "unknown" after the timeout).
- **Guard tests (`platform:paper-plugin`):** the bundled `database.yml` and `config.yml` parse
  into their records.
- **Live server, manual (`runServer`):** the plugin enables against a local MariaDB, creates
  `friends_schema_version` and the three tables, adds a row for a joining player and updates
  `lastSeen` on rejoin, logs which name source it chose with and without Namebook installed, and
  `getServicesManager().load(FriendsApi.class)` returns the service. `ServerCacheNames` can only be
  checked here. These are reported as verified by hand, not covered by tests.

## Known limitations

- **One server only.** The cache is per server. Two servers sharing the database would each
  serve stale profiles for players changed on the other until they rejoin.
  A network setup would need a messaging layer, which nothing
  needs today.
- **Names in a cached profile are fixed when it is built.** A friend who renames shows the old
  name until the profile is next rebuilt (the owner rejoins, or a write touches it).
- **Without Namebook, names come only from the server's user cache.** Paper keeps a limited number
  of recent players there, so friends who have not played for a while show the placeholder name,
  and `/friend add` cannot find them by name. Production runs Namebook, so this only affects other
  setups.
- **A player who has never joined a server running Friends cannot be added**, even when Namebook
  knows their name: they have no settings row.
- **A database outage at login leaves that player without a profile** until the outage ends and
  the retry at join succeeds, instead of keeping them out. Players who joined during the outage
  are not retried again until they rejoin.
- **No pagination in the API.** `FriendProfile` carries the whole friends list. Friend lists in
  the hundreds are fine; tens of thousands would not be.
