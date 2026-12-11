<div align="center">
  <a href="https://github.com/ArtelTroyard/nova-display"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/images/nova-display-banner.jpg" width="900" alt="Nova Display"></a>
</div>
<div align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.18.2--26.4-6c5ce7?style=for-the-badge&logo=minecraft&logoColor=white" alt="Minecraft Version">
  <img src="https://img.shields.io/badge/Release-v1.0.0-510000?style=for-the-badge" alt="Release">
  <img src="https://img.shields.io/badge/Mod%20Loader-Fabric%20%7C%20NeoForge%20%7C%20Forge%20%7C%20Paper%20%7C%20Folia-0984e3?style=for-the-badge" alt="Platforms">
  <a href="https://github.com/ArtelTroyard/nova-display#ai-disclosure"><img src="https://img.shields.io/badge/AI-Assisted-e67e22?style=for-the-badge" alt="AI-assisted: see AI disclosure"></a>
</div>
<div align="center">
<a href="https://www.curseforge.com/minecraft/mc-mods/nova-display"><img src="https://i.imgur.com/p3OZHhH.png" height="48" alt="CurseForge"></a>
<a href="https://github.com/ArtelTroyard/nova-display"><img src="https://i.imgur.com/fd254hJ.png" height="48" alt="GitHub"></a>
</div>

# Nova Display

**Real video screens for Minecraft.** Build a wall of black concrete, turn it into a display, paste
a link, and everyone nearby watches together. Queue up videos, sync screens side by side, and manage every
display on your server from one screen.

**[Wiki](https://github.com/ArtelTroyard/nova-display/wiki)** ·
**[Download](https://www.curseforge.com/minecraft/mc-mods/nova-display)** ·
**[Report a bug](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md)** ·
**[Roadmap](https://github.com/ArtelTroyard/nova-display#roadmap)** ·
**[Project board](https://github.com/users/ArtelTroyard/projects/3)** ·
**[Credits](https://github.com/ArtelTroyard/nova-display/wiki/Credits)**

> **Status: server-verified, client testing pending.** Every target builds, and Fabric, NeoForge,
> Paper and Folia 26.3 servers boot cleanly with it, but it hasn't been played on a real client
> yet. See [Build status](https://github.com/ArtelTroyard/nova-display#build-status).

Nova Display continues **[Dream Displays](https://github.com/arnodoelinger/dreamdisplays)** by
**arnodoelinger**, under the same LGPL-3.0 license. See
[Credits & attribution](https://github.com/ArtelTroyard/nova-display#credits--attribution).

---

## Features

- **Tabbed display menu.** Playback, Access & sync, Advanced and Moderation tabs, with a search box
  that filters settings as you type and a hover tooltip on every row.
- **Video queue.** Line up videos per display, from the menu or with `/display queue`, and skip or
  remove entries from the Advanced tab.
- **Loop, Powered and Audio range.** Replay a video, switch a display off without losing its place,
  and set how far its audio carries, separately from render distance.
- **Sync Groups.** Link two neighbouring displays so playback, seeking and the queue mirror across
  both.
- **Server Staff access.** A moderation tier the display's owner can't override.
- **Admin screen.** `/display admin` lists every display on the server, with remote power, loop and
  delete controls.
- **Drop-in upgrade.** Worlds, configs and permission nodes from Dream Displays keep working.

## Supported sources

Paste a link and Nova Display streams it, with selectable quality (auto, or a fixed resolution)
and, for YouTube, a choice of audio language.

| | Source | What's supported |
|---|---|---|
| <img src="https://cdn.simpleicons.org/youtube" width="32" height="32" alt="YouTube"> | **YouTube** | Videos and livestreams, with audio-language selection |
| <img src="https://cdn.simpleicons.org/twitch" width="32" height="32" alt="Twitch"> | **Twitch** | Channels, VODs, and clips |
| <img src="https://cdn.simpleicons.org/kick" width="32" height="32" alt="Kick"> | **Kick** | Channels and VODs |
| <img src="https://cdn.simpleicons.org/bilibili" width="32" height="32" alt="Bilibili"> | **Bilibili** | Videos, live rooms, and `b23.tv` short links |
| <img src="https://cdn.simpleicons.org/vimeo" width="32" height="32" alt="Vimeo"> | **Vimeo** | Videos |
| <img src="https://cdn.simpleicons.org/googledrive" width="28" height="28" alt="Google Drive"><br><img src="https://cdn.simpleicons.org/dropbox" width="28" height="28" alt="Dropbox"><br><img src="https://cdn.simpleicons.org/imgur" width="28" height="28" alt="Imgur"> | **Direct links** | Raw video files or streaming manifests, including recognized Google Drive, Dropbox, and Imgur (`.gifv`) share links |
| <img src="https://cdn.simpleicons.org/googlechrome" width="32" height="32" alt="Web"> | **Anything else** | Passed to the extractor chain as a best-effort fallback |

Source support is unchanged from Dream Displays (verified against `MediaPlatform.kt` and
`CustomMediaUrls.kt`).

## Getting started

| | |
|---|---|
| **Client loaders** | Fabric, NeoForge, Forge |
| **Server** | Paper or Folia plugin, or the mod's own server side on Fabric / NeoForge / Forge |
| **Minecraft** | `26.3` is the main target; `1.18.2`, `1.19.4`, `1.20.1`, `1.21.1`, `1.21.11`, `26.1.2`, `26.2` and `26.4` are also built |
| **Java** | `17` up to `1.20.1`, `21` for the `1.21.x` targets, `25` for `26.x` |
| **Fabric requirements** | Fabric Loader `>= 0.19` + Fabric API |

Every new client-to-server action works on all four client/server combinations above, through the
same permission checks.

1. Install the jar for your loader and Minecraft version on the client, and the plugin or mod on the
   server.
2. Build a flat wall from **black concrete** (slabs and stairs of it count too).
3. Hold a **diamond axe**: left-click one corner, right-click the opposite corner.
4. Look at it and run `/display create`.
5. **Sneak + right-click** the display to open its menu, then paste a link into the search box.

Picking the right file, upgrading from Dream Displays and server setup are covered in the
**[wiki](https://github.com/ArtelTroyard/nova-display/wiki)**.

## What's new compared with Dream Displays

| Area | Dream Displays | Nova Display |
|---|---|---|
| Display menu | One settings panel: quality, brightness, 3D audio, playback mode, access | Four tabs with Loop, Powered and Audio range rows, a queue list, Sync Group controls, and a search box that filters rows as you type |
| Playback | One video at a time, set-and-replace | Per-display video queue: a "+" on any search result queues it, or use `/display queue` |
| Looping | No loop control | Loop toggle, off by default, auto-locked during live streams |
| Multi-screen setups | Each display is standalone | Sync Groups link adjacent displays so playback mirrors across them |
| Server administration | Must stand at a display to manage it | Server-wide Admin screen (`/display admin`) to view/power/loop/delete any display remotely |
| Access control | Owner, region members, or locked | Adds a Server Staff tier for moderation that the owner can't override |
| Audio | Tied to render distance | Independent per-display audio range |
| On/off | No concept of "off" short of deleting | Powered switch that pauses without losing playback position |

### The display menu
The display menu is split into four tabs. **Playback** holds the video preview, search and
suggestions, and the **Loop**, **Powered** and **Audio range** rows next to the original Quality,
Brightness and 3D audio. **Access & sync** holds Playback mode and Access. **Advanced** lists the
queue (remove any entry, or Skip) and the Sync Group (with a **Remove sync** button).
**Moderation** holds Report and Delete. A **search box** in the tab strip filters the rows as you
type and marks other tabs that match, and every row has a hover tooltip explaining it.

#### Playback tab
The video preview with play / pause, seek bar and volume, search and suggestions, and the video and
audio settings, including Loop, Powered and Audio range.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-playback-render.png" width="760" alt="UI render of the Playback tab"></div>

*UI render of the Playback tab: a design mockup, not an in-game screenshot. Videos and names are
examples, and in game the menu uses Minecraft's own panel and button art.*

---

#### Access & sync tab
Playback mode (Local, Synced or Broadcast) and Access, which sets who may control the display.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-access-render.png" width="760" alt="UI render of the Access &amp; sync tab"></div>

*UI render of the Access & sync tab: a design mockup, not an in-game screenshot. In game the menu
uses Minecraft's own panel and button art.*

---

#### Advanced tab
The display's video queue, with a remove button on each entry and **Skip**, and its Sync Group,
with the linked display and a **Remove sync** button.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-advanced-render.png" width="760" alt="UI render of the Advanced tab with the queue and Sync Group"></div>

*UI render of the Advanced tab: a design mockup, not an in-game screenshot. Videos and names are
examples, and in game the menu uses Minecraft's own panel and button art.*

---

#### Moderation tab
**Report** flags the display to server staff, and **Delete** removes it (owner or staff only).

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-moderation-render.png" width="760" alt="UI render of the Moderation tab"></div>

*UI render of the Moderation tab: a design mockup, not an in-game screenshot. In game the menu uses
Minecraft's own panel and button art.*

---

### Queue & playback controls
- **Video queue:** queue videos to play after the current one, per display. In the menu, the small
  **+** on a search result or suggestion card adds it to the queue (clicking the card itself still
  plays it right away). The menu's Advanced tab lists the queue, with a remove button on each entry
  and **Skip**; `/display queue` adds, removes, skips, clears and lists.
- **Loop toggle:** replays a display's video from the start instead of stopping at the end.
  Defaults to **off** for new displays, and is automatically locked (forced off, non-editable)
  while a display is playing a live stream.
- **Powered switch:** turns a display on or off without losing its place in the video.
- **Per-display audio range:** sets the max distance in blocks a display's audio can be heard at,
  independently of its visual render distance.

### Sync Groups
Link two **physically adjacent** displays (touching, or separated by a single wall block) into a
Sync Group. Playback, seeking, video changes, and the video queue all mirror across both screens,
while each display keeps its own independent audio range, loop state, and access rules. The menu's
Advanced tab shows the linked display and has a **Remove sync** button.

### Access modes
A new **Server Staff** access tier joins the existing access modes:

| Access mode | Who can control the display |
|---|---|
| Display Owner/Creator | Whoever placed the display can always manage it (except under Server Staff mode, see below) |
| Region members | Anyone who is a member (or owner) of the WorldGuard region the display stands in |
| Locked | Only the display's owner and server admins |
| Server Staff | Only players holding server-staff permission. This **deliberately excludes the owner**, so staff can moderate a display even if its owner is unreachable or uncooperative. Once set, only staff can turn it back off. |

### Admin screen (`/display admin`)
An operator-only screen listing every display on the server at a glance (world, coordinates, owner,
playback mode, Sync Group link status, and URL), with per-row controls to power on/off, toggle
loop, or delete any display remotely, plus a mass enable/disable-all action, all without needing to
stand next to the display.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/admin-render.png" width="760" alt="UI render of the Nova Display Admin screen"></div>

*UI render of the Admin screen: a design mockup, not an in-game screenshot. Owners, coordinates and
links are examples, and in game the screen uses Minecraft's own panel and button art.*

<!-- Replace with a real in-game screenshot when one exists (issue #4). -->

## Commands

All commands live under `/display`. `this` targets the display you're looking at; `<id>` targets
one by name or remote id. The same tree is registered on every target: `VanillaCommandTree.kt` for
Fabric / NeoForge / Forge, `CommandRegistrar.kt` for the Paper plugin. Verified against both.

| Command | Arguments | What it does |
|---|---|---|
| `/display create` | — | Create a new display where you're looking |
| `/display video` | `this\|<id> <url> [lang]` | Set the video (and optional language) for a display |
| `/display name` | `this\|<id> [name]` | Give a display a space-free alias usable as its id |
| `/display info` | `this\|<id>` | Show details of a display |
| `/display delete` | `this\|<id>` | Delete a display |
| `/display list` | `[filter] [value] [page]` | List all displays, optionally filtered by `mine`, `sync`, `world`, or `owner` |
| `/display loop` | `this\|<id> [on\|off]` | Toggle whether a display replays from the start |
| `/display power` | `this\|<id> [on\|off]` | Turn a display itself on or off |
| `/display audiorange` | `this\|<id> [blocks\|auto]` | Set the max distance a display's audio can be heard at |
| `/display link` | `this\|<id> <other>` | Link two adjacent displays into a Sync Group |
| `/display unlink` | `this\|<id>` | Unlink a display from its Sync Group |
| `/display queue` | `this\|<id> add\|remove\|clear\|skip\|list [...]` | Manage a display's video queue |
| `/display schedule` | `this\|<id> play\|pause\|cancel [time]` | Schedule a play/pause for later |
| `/display fullscreen start` | `id\|url [flags]` | Force a fullscreen broadcast to players |
| `/display fullscreen stop` | `<id>` | Stop a running fullscreen broadcast |
| `/display fullscreen list` | — | List active fullscreen broadcasts |
| `/display on` / `/display off` | `[player]` | Enable/disable displays for yourself or a target player |
| `/display admin` | — | Open the server-wide Admin screen (operators only) |
| `/display stats` | — | Show mod usage statistics |
| `/display reload` | — | Reload the configuration |
| `/display help` | — | Show the in-game command list |

## Permissions

Node strings come straight from `ServerConfigModel.kt`'s `PermissionsSection`, and the checks from
each command branch in `VanillaCommandTree.kt` / `CommandRegistrar.kt`. "Fallback" is what applies
when no permissions plugin (e.g. LuckPerms) is installed, or the node is undefined: on Fabric /
NeoForge / Forge "Operator" means op level 2, and on Paper it is whatever the server grants by
default. The nodes keep the `dreamdisplays.` prefix so existing permission setups carry over.

| Command | Permission node | Fallback without a perms plugin |
|---|---|---|
| `create` | `dreamdisplays.create` | Everyone |
| `video` | `dreamdisplays.video` | Everyone |
| `name` | `dreamdisplays.name` | Everyone |
| `info` | `dreamdisplays.info` | Everyone |
| `delete` (own display) | `dreamdisplays.delete` | Everyone |
| `delete` (anyone's display) | `dreamdisplays.delete.others` | Operator |
| `list` | `dreamdisplays.list` | Operator |
| `loop` | `dreamdisplays.lock` | Everyone |
| `power` | `dreamdisplays.lock` | Everyone |
| `audiorange` | `dreamdisplays.lock` | Everyone |
| `link` / `unlink` | `dreamdisplays.lock` | Everyone |
| `queue` | `dreamdisplays.video` | Everyone |
| `schedule` | `dreamdisplays.schedule` | Everyone |
| `fullscreen start` | `dreamdisplays.fullscreen.start` | Operator |
| `fullscreen stop` | `dreamdisplays.fullscreen.stop` | Operator |
| `fullscreen list` | `dreamdisplays.fullscreen.list` | Operator |
| `fullscreen` (network-wide flag) | `dreamdisplays.fullscreen.network` | Operator |
| `on` / `off` (self) | — | Everyone |
| `on` / `off` (targeting another player) | `dreamdisplays.toggle.others` | Operator |
| `admin` | `dreamdisplays.delete.others` | Operator |
| `stats` | `dreamdisplays.stats` | Operator |
| `reload` | `dreamdisplays.reload` | Operator |
| `help` | `dreamdisplays.help` | Everyone |

## Roadmap

Target: **Sunday, December 20, 2026**. Follow progress on the
[Roadmap: Dec 20 milestone](https://github.com/ArtelTroyard/nova-display/milestone/1), or see
every task with its status and priority on the **[project board](https://github.com/users/ArtelTroyard/projects/3)**.
The reliability fixes are the priority for that date; the new features are best effort and will
arrive in a later feature release after 1.0.0 has been tested on a live server.

**Done so far** (as of December 11, 2026)

| Change | What it did |
|---|---|
| [#3](https://github.com/ArtelTroyard/nova-display/issues/3), [#7](https://github.com/ArtelTroyard/nova-display/pull/7) | Added the Nova Display settings, including the queue limits, to the generated `config.toml` |
| [#6](https://github.com/ArtelTroyard/nova-display/pull/6) | Removed bStats usage statistics from the Paper / Folia plugin |
| [#8](https://github.com/ArtelTroyard/nova-display/pull/8), [#14](https://github.com/ArtelTroyard/nova-display/issues/14), [#15](https://github.com/ArtelTroyard/nova-display/pull/15) | Connected release publishing to the Nova Display CurseForge page, with uploads switched off until 1.0.0 passes its live server test |
| [#9](https://github.com/ArtelTroyard/nova-display/pull/9) | Added the AI disclosure to this page |
| [#16](https://github.com/ArtelTroyard/nova-display/issues/16) ([#17](https://github.com/ArtelTroyard/nova-display/pull/17), [#18](https://github.com/ArtelTroyard/nova-display/pull/18)) | Built the tabbed display menu: Playback, Access & sync, Advanced and Moderation tabs, the queue list with Skip, and Remove sync |

**Reliability fixes**

| Issue | What it fixes |
|---|---|
| [#1](https://github.com/ArtelTroyard/nova-display/issues/1) | Short or newly uploaded videos can freeze past their end |
| [#2](https://github.com/ArtelTroyard/nova-display/issues/2) | YouTube "station" streams stutter more than normal live streams |
| [#5](https://github.com/ArtelTroyard/nova-display/issues/5) | Restore the native video decoder for Intel Macs |

**New features**

| Issue | What it adds |
|---|---|
| [#10](https://github.com/ArtelTroyard/nova-display/issues/10) | UI color presets, so you can pick a panel color instead of the fixed Nova red |
| [#11](https://github.com/ArtelTroyard/nova-display/issues/11) | Open the Admin screen from Mod Menu (operators only) |
| [#12](https://github.com/ArtelTroyard/nova-display/issues/12) | Server-wide lockout: one switch that stops non-staff players from placing or changing displays |
| [#13](https://github.com/ArtelTroyard/nova-display/issues/13) | Optional speakers, placed by command, that play a display's audio from another spot (normal audio stays the default) |

**Project housekeeping**

| Issue | What it covers |
|---|---|
| [#4](https://github.com/ArtelTroyard/nova-display/issues/4) | Replace the composed UI images with real in-game screenshots |

Have an idea or found a bug? See [Reporting bugs](https://github.com/ArtelTroyard/nova-display#reporting-bugs).

## Reporting bugs

Found a problem? Report it on the **[Nova Display issue tracker](https://github.com/ArtelTroyard/nova-display/issues)**
([open a bug report](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md)), not on the original Dream Displays project, and not in CurseForge
comments, where it's easy to miss. Please include:

- your mod loader (Fabric / NeoForge / Forge / Paper / Folia), Minecraft version and Nova Display version
- the **client** `logs/latest.log`, plus the server log if it involves commands, syncing or the Admin screen
- the video link, if it's about playback, and what you expected to happen

## AI disclosure

Nova Display is developed with help from AI tools, mainly Anthropic's Claude, which is used to
write and review code, documentation and release notes. ArtelTroyard reviews every change and
hand-tests builds on a live server and client before they are released.

This covers the Nova Display rework. It is noted here so you can decide for yourself whether that
matters to you; bug reports are welcome either way.

## Credits & attribution

**Dream Displays**, the original mod, its concept, its base architecture, its original branding,
and its community, was created by **[arnodoelinger](https://github.com/arnodoelinger/dreamdisplays)**.
Original in-game renders/screenshots, where any remain in this repo, are credited to
**@WHYSUMI**.

This repository, **[ArtelTroyard/nova-display](https://github.com/ArtelTroyard/nova-display)**,
is a **fork**, released as **Nova Display** (first published as "Dream Displays 2.0"). Only the
**rework** found here (the new features, UI, and commands described above) and the Nova Display
name, logo and red theme are the work of **ArtelTroyard**. Everything else belongs to arnodoelinger
and the original Dream Displays project and contributors. Both are licensed under
[LGPL-3.0](https://www.gnu.org/licenses/lgpl-3.0.en.html#license-text).

The full list of credits is on the **[Credits](https://github.com/ArtelTroyard/nova-display/wiki/Credits)** wiki page.

Internally the mod still uses the `dreamdisplays` id (permission nodes, data and config folders,
network channels), so worlds and servers that ran Dream Displays keep working when they switch.

The original creator's own links, for the original mod (**please do not report bugs from this
fork in any of these: they belong to the original project, not this rework**):

- Discord: https://discord.com/invite/uwMMZ2KWk6
- Modrinth: https://modrinth.com/plugin/dreamdisplays
- CurseForge: https://www.curseforge.com/minecraft/mc-mods/dreamdisplays
- Ko-fi (support the original creator): https://ko-fi.com/arnodoelinger

If you hit a problem with Nova Display specifically, please open an issue on
[ArtelTroyard/nova-display](https://github.com/ArtelTroyard/nova-display/issues) instead.

## Build status

What has been checked, by this repo's own GitHub Actions workflows:

| Check | Result |
|---|---|
| Compile and package, all 9 Minecraft targets (`ci.yml`) | Pass |
| Native libraries, all 6 platforms | Pass |
| Fabric 26.3 dedicated server boots to `Done`, no mixin or startup errors (`boot-test.yml`) | Pass |
| NeoForge 26.3 dedicated server boots to `Done`, no mixin or startup errors | Pass |
| Paper plugin loads and enables on Paper 26.3 and on Folia 26.3, no errors | Pass |
| `/display` command tree registered on all four | Pass |
| Upgrade: a world with a display saved by the original mod (Dream Displays 1.10.12) boots on Nova Display and keeps it | Pass |
| Unit tests and protocol-schema check | Pass |
| A real Fabric 26.3 client starts with the mod; Nova Display initialises (native decoder, FFmpeg) | Pass |
| Playing on a real client: the display menu, the Admin screen, video playback | **Not yet tested** |

A server boot never loads client code, so the last row is the one still open. Before relying on it,
join with the Nova Display client and open a display's menu and the `/display admin` screen.

## For developers

The project builds one Minecraft version at a time via [Stonecutter](https://github.com/kikugie/stonecutter).
`versions.json`'s `active` field sets the default, and each entry in that file pins the loader, API
and toolchain versions for its Minecraft version. `versions/active.txt` selects a version locally
and is not tracked, so changing it affects only your own checkout.

The default is **26.3** because that is the version Nova Display is aimed at. Every other version in
the list is still selectable and still carries its version guards, but 26.3 is the one the defaults
are tuned for.

### Notes for the 26.3 default

The Nova Display code touches none of the APIs that moved at 26.2 or 26.3, because the new UI draws through
the existing `compat/` layer rather than Blaze3D or renderpearl directly. Two build-configuration
items are worth knowing about:

- **LWJGL is pinned for the transformer, from 26.3 up.** Minecraft ships LWJGL 3.4.3 there, whose
  Java-27 multi-release classes the Architectury transformer's bundled ASM cannot read. The Forge
  and NeoForge builds force build-time resolution to 3.4.1; runtime still uses the game's own copy.
  If `transformProduction*` still fails with `Unsupported class file major version`, the Loom
  version in `versions.json` is the next thing to raise.
- **Resource pack format is declared per version.** `pack.mcmeta` is templated from
  `resource.pack.format` in `versions.json` rather than carrying one hardcoded number for every
  target. `1.21.11` and `26.4` have no entry, because their correct value could not be confirmed
  from a primary source; those two fall back to the previous hardcoded `15` and log a build warning
  saying so. Everything else, 26.3 included, uses its real value.

| Version | Resource pack format |
|---|---|
| `1.18.2` | 8 |
| `1.19.4` | 13 |
| `1.20.1` | 15 |
| `1.21.1` | 34 |
| `1.21.11` | unconfirmed — falls back to 15 |
| `26.1.2` | 84 |
| `26.2` | 88 |
| `26.3` | 97 |
| `26.4` | unconfirmed — falls back to 15 |

## License

[LGPL-3.0](https://www.gnu.org/licenses/lgpl-3.0.en.html#license-text), same as the original Dream Displays project. See [LICENSE](LICENSE).
