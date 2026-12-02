# Friends

A Paper plugin for friends, friend requests, favourites and statuses.

## Build

- `./gradlew build`: compiles, runs Checkstyle and every test, and builds
  `platform/paper-plugin/build/libs/friends-paper-<version>.jar`.
- `./gradlew test`: tests only. The database tests start MariaDB 11.7 in Testcontainers, so they
  need a running Docker daemon, and fail (not skip) without one.
- Local server: `docker compose -f compose.dev.yml up -d --wait`, then
  `./gradlew :platform:paper-plugin:runServer`. Point
  `platform/paper-plugin/run/plugins/Friends/database.yml` at `mariadb://localhost:3308/friends`
  (user and password `friends`).

- Live-server tests: `./gradlew :platform:paper-plugin:plugwrightTest --no-configuration-cache`
  (plugwright 3.0.0 does not support the configuration cache). They start `compose.dev.yml`'s
  MariaDB, provision Paper 26.3 with ViaVersion and ViaBackwards 5.12.2 and PlaceholderAPI
  2.12.3, and run the specs in `platform/paper-plugin/src/test/e2e/tests/` with mineflayer bots on
  1.21.11. Never wired into `build`. A failing spec's cause is usually in `src/test/e2e/generated/local/run/logs/latest.log`;
  `plugwrightCleanLocal` wipes the test server.

Java 25, Paper 26.3 (`26.3.build.211-stable`), Gradle 9.4.0. Versions live only in
`gradle/libs.versions.toml`; the project version only in `gradle.properties`.

## Release

Only `api` is published, as `com.minecraftcitiesnetwork:friends-api` (`friends-publish` in
`buildSrc`), to `maven.minecraftcitiesnetwork.com`. `deploy.yml` publishes the snapshot on every
push to `main`, and a release when a GitHub release is published; that run also attaches
`friends-paper-<version>.jar` to the release. The tag is the bare version (`1.0.0`, no `v`) and
must equal `gradle.properties`, so push the version commit before publishing the release;
afterwards open the next `-SNAPSHOT`. Credentials are the repository secrets `MAVEN_USERNAME` and
`MAVEN_PASSWORD`.

## Modules

| Module | Holds | May depend on |
| --- | --- | --- |
| `api` | `FriendsApi`, the profile records, the sealed result types, the Bukkit events (`api.event`) | Paper, compile only, for the event classes alone |
| `core` | `FriendService` (the rules), `FriendCache`, `PlayerNames`, `FriendEvents`, MyBatis mappers, migrations, settings records | `api`, MyBatis, MariaDB driver, Configurate core, plugin-infrastructure |
| `platform:paper-plugin` | `FriendsPlugin`, config loading, `/friend` (`FriendCommand`) and `/f` (`MenuCommand`), `FriendActions` (shared by both), `FriendReplies`, `FriendNotifier`, the menus (`gui`), the resource pack and `NexoPackHook`, `PlayerConnectionListener`, the name sources, `BukkitFriendEvents`, the PlaceholderAPI expansion | `core`, Paper, plugin-infrastructure; `namebook-api`, `nexo` and `placeholderapi` compile only |

No Bukkit import in `core`, and none in `api` outside `api.event`; `core` has no Paper on its
classpath, so the build rejects one there. Shaded libraries are relocated in
`buildSrc/src/main/kotlin/friends-shared-relocation.gradle.kts` and nowhere else.

## Rules worth knowing before changing things

- **One database thread.** All database work runs on the single `Friends database` executor, so
  each operation sees the one before it and concurrent accepts or removes cannot interleave.
  Keep it that way unless you also keep per-player ordering.
- **New migration:** add `core/src/main/resources/sql/migrations/V<n>__<description>.sql` *and*
  a step in `FriendsSchemaMigrator.STEPS`. A file without a step never runs. Never edit a shipped
  migration.
- **Names:** Friends stores UUIDs only. Names come through `PlayerNames`: `NamebookNames` when
  Namebook is installed (optional dependency, on production), `ServerCacheNames` otherwise. Only
  `NamebookNames` may import Namebook's types.
- **Cache:** `FriendCache` holds immutable `FriendProfile`s for online players; the service swaps
  whole profiles after each commit, and refreshes cached friends when a player's status,
  settings or last-seen time change.
- **Presence:** another plugin can hide an online player from some friends with a `PresenceFilter`
  (Vanish does). Never ask "is this player online" without a viewer: use the one `Visibility`
  built in `FriendsPlugin` (`FriendActions.onlineFriends` for a whole list). Last seen is written
  by `FriendService.arrived` at join (by `load` only for a new player's row), by the API's
  `announceJoined` and `announceLeft`, and by `unload`/`unloadAll` only for a session
  `FriendService` recorded as visible. Never ask a filter when a player leaves: at shutdown the
  hiding plugin has already removed it. Spec:
  `docs/superpowers/specs/2026-11-22-friends-presence-design.md`.
- **Config:** Configurate records with kebab-case `@Setting` keys. The operator's file is never
  written back; `defaults/` holds the bundled copy. `config.yml` is read into both `CoreSettings`
  (core) and `ChatSettings` (paper).
- **Messages:** every player-facing sentence is in `messages.yml`; a new message needs the YAML
  line *and* a `MessageKeys` constant (`MessageKeysTest` fails otherwise). Runtime values go in
  through `MessageContainer.value`, click actions are attached in Java, and `FriendReplies` maps
  every result case with an exhaustive `switch`.

## Design and remaining work

- Spec: `docs/superpowers/specs/2026-11-08-friends-core-design.md`.
- Piece 2, commands and messages: `docs/superpowers/specs/2026-11-08-friends-commands-design.md`.
- Piece 3, GUI: `docs/superpowers/specs/2026-11-08-friends-gui-design.md`.
- Piece 4, PlaceholderAPI and events: `docs/superpowers/specs/2026-11-08-friends-integrations-design.md`.
- Optional plugins (Namebook, Nexo, PlaceholderAPI) are declared `load: BEFORE`, `required: false`,
  `join-classpath: true`, and each is named by exactly one class (`NamebookNames`, `NexoPackHook`,
  `FriendsExpansion`), created only after checking the plugin is there.

## Live-server tests

- Mineflayer cannot speak 26.3, so the bots join as 1.21.11 through ViaBackwards.
  `src/test/e2e/plugins/client-version.ts` pins that version (plugwright would hand the bots the
  server's) and joins one warm-up bot before the first test (the first join is slow).
- The plugwright `writeFiles` block seeds the test server's `server.properties` (plugwright then
  adds its own keys): `white-list=false` (26.3's default is true) and a flat world. On normal terrain the bots were
  sometimes kicked with "Invalid move player packet received", a translation problem, not Friends.
  It is rarer on the flat world but not gone (about one run in eighteen); a rerun passes.
- Bots get random `pw_…` names per test, so friendships left in the database never collide.
  Assert on the shipped `messages.yml` wording as plain text; menus are found by their title glyph.

## GUI

- The resource pack lives in `platform/paper-plugin/src/main/resources/pack/` and is copied to
  `plugins/Friends/pack/` on every start; `NexoPackHook` (the only class naming Nexo) adds it to
  Nexo's pack. Item models are `friends:<name>` (`Items`), menu backgrounds are font glyphs
  (`GuiTitles`), and the slots in `MenuLayout` are what the art is drawn for: change them only
  together with the textures.
- A button that starts an operation uses `Menu.setTask`/`setWideTask` with the operation and what
  follows it (close or reopen the menu); further clicks are ignored. `set` is for navigation only.
- Item text is in `messages.yml` under `gui.*`. Blank lore lines must be written `'<gray>'`:
  `MessageContainer` drops blank list entries.
