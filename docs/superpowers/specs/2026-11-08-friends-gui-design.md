# Friends: GUI and resource pack design

**Date:** 2026-11-08
**Status:** Agreed (the user asked for pieces 2 to 4 to proceed without a review stop)
**Scope:** piece 3 of 4. Builds on the core and commands specs.

## Goal

Custom-art menus, opened with `/f`, drawn by the plugin's own
resource pack, which is added to the pack Nexo generates.

## The resource pack

The pack lives in
`platform/paper-plugin/src/main/resources/pack/`: item models under the `friends` namespace
(buttons, `big_head`, `little_head`, `empty`) and the menu backgrounds as font
glyphs U+EF00 to U+EF05 in `minecraft:default`, with U+EF0F a −18 space that lines a background
up with the inventory frame.

`GuiPack` copies the jar's `pack/` folder to `plugins/Friends/pack/` on every start, replacing
what is there: the pack belongs to the plugin, not the operator, so it must match the jar. A
path that would land outside the folder is skipped.

`NexoPackHook` is the only class that names Nexo's types. It listens for
`NexoPrePackGenerateEvent` and calls `addResourcePack(packFolder)`. `paper-plugin.yml` declares
Nexo with `load: BEFORE`, `required: false` and `join-classpath: true`, so Nexo is enabled before
Friends and its classes are visible; the hook is registered only when
`isPluginEnabled("Nexo")`. Nexo is `compileOnly` at `com.nexomc:nexo:1.29.1`, from
`https://repo.nexomc.com/releases` (groups `com.nexomc` and `team.unnamed`).

Without Nexo, menus still open and work; they show plain items and no background.

## Menus

A small menu framework replaces RyseInventory: `Menu` is an `InventoryHolder` holding a click
action per slot; `MenuListener` cancels every click and drag in a Friends menu and runs the
slot's action. Titles are the background glyphs in white. Every item's name and lore come from
`messages.yml` (`gui.*`), rendered without italics. Slots are fixed, because they are
what the art is drawn for:

| Menu | Title glyph | Contents |
| --- | --- | --- |
| Main (`/f`) | U+EF00 | Own 2x2 head at 10 (with 0, 1, 9); settings at 2; requests at 11 (`notify` model when there are requests, `no_notify` when not); sorting at 35; previous 36, next 44; friends in columns 1 to 7 of rows 3 to 5 (21 per page) |
| Requests (`/f requests`) | U+EF01 | Back at 48 to 50; previous 18, next 26; one request per row in rows 0 to 4, columns 1 to 7: head, accept over three slots, deny over three slots |
| Settings (`/f settings`) | U+EF02 | Requests toggle at 10, notifications toggle at 19, next page at 35, back at 48 to 50 |
| Settings 2 | U+EF03 | Last-seen toggle at 10, previous page at 27, back at 48 to 50 |
| Profile (a clicked head) | U+EF04 | 2x2 head at 10; back at 48 to 50; then by relationship: friends → favourite toggle at 2 and remove at 8; incoming request → accept at 12 to 14 and deny at 21 to 23; outgoing request → "already requested" at 22; otherwise → send request at 20 to 24 |

A button spread over several slots puts the art on the first and an invisible (`empty` model)
copy on the rest, so the whole drawn area is clickable.

Sorting cycles favourites first (then online), alphabetical, last seen, and friendship start;
right-click reverses it. The choice is remembered per player until they leave.

Heads: an online player's head uses their live profile. Paper's cache rarely holds an offline
player's skin, so `Skins` looks missing ones up from Mojang (`PlayerProfile.update()`, off the main
thread, 10-second timeout) and keeps the 2,000 most recently used, along with the skin of each
player who leaves. A lookup that fails or finds no skin, as for a Bedrock player, waits 5 minutes
before it is tried again. A menu opens at once; a head without a known skin carries only its UUID,
and when the lookups finish `Items.reskin` puts the skins on those heads in place. Heads draw with
`minecraft:player_head`, which reads the skin from the item's profile: `minecraft:head` with
`kind: player` always draws the default skin, and the client does not look up a head that carries
only a name. Nothing on the main thread waits on Mojang.

Actions call `FriendsApi` and reply in chat with `FriendReplies`, exactly as the commands do. A
toggle reopens its menu when the change is done. A menu ignores clicks while one of its actions
is still running, so no toggle cooldown is needed.

## Command

`/f` with `/f requests` and `/f settings`, permission `friends.command.menu` (default `true`).

## Conventions

`commands`, `localisation`, `threading`, `testing`, `code-style`.

## Testing

- `GuiPackTest`: extraction from a jar built in a temp folder: files land, a stale file is
  removed, a `../` entry is skipped.
- `MenuLayoutTest`: the friend slots, the request rows, page counts.
- `FriendSortTest`: each order and its reverse.
- `ItemTextTest`: a multi-line lore key renders as one component per line, without italics, with
  values inserted as plain text.
- `MessageKeysTest` covers the new `gui.*` keys.
- Live server, by hand: every menu and button with and without Nexo, the pack in Nexo's output,
  head skins, title alignment.

## Known limitations

- **No status menu.** An anvil status editor is not built; Paper 26.3
  has no stable API for reading anvil text. `/friend status <text>` sets a status.
- **The layout is fixed in code.** The pack's art only fits one layout.
- **Nexo may build its pack before Friends registers the hook** on the very first start; `/nexo
  reload pack` then includes it. Not yet seen on a live server.
- **Head skins for offline players** come from Paper's profile cache; a player missing from it
  shows the default skin.
