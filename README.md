<div align="center">
  <a href="https://github.com/ArtelTroyard/nova-display"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/images/nova-display-banner.jpg" width="900" alt="Nova Display: a Minecraft village gathered around a big outdoor screen"></a>
</div>
<div align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.18.2--26.4-6c5ce7?style=for-the-badge&logo=minecraft&logoColor=white" alt="Minecraft Version">
  <img src="https://img.shields.io/badge/Release-1.0.1-510000?style=for-the-badge" alt="Release">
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
**[Download](https://github.com/ArtelTroyard/nova-display/releases/latest)** ·
**[Report a bug](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md)** ·
**[Roadmap](https://github.com/ArtelTroyard/nova-display#roadmap)** ·
**[Project board](https://github.com/users/ArtelTroyard/projects/3)** ·
**[Credits](https://github.com/ArtelTroyard/nova-display/wiki/Credits)**

> **Status: released.** Nova Display 1.0.1, the first bug-fix patch, came out on December 23, 2026.
> Back up your world before updating, and update the server and every client together.
> Download it from the [GitHub releases page](https://github.com/ArtelTroyard/nova-display/releases/latest). The
> CurseForge files are waiting for CurseForge's review. Known bugs are listed under
> [Roadmap](https://github.com/ArtelTroyard/nova-display#roadmap). See
> [Build status](https://github.com/ArtelTroyard/nova-display#build-status).

Nova Display continues **[Dream Displays](https://github.com/arnodoelinger/dreamdisplays)** by
**arnodoelinger**, under the same LGPL-3.0 license. See
[Credits & attribution](https://github.com/ArtelTroyard/nova-display#credits--attribution).

Hang a screen in your base and watch with whoever drops by. In **Synced** mode everyone sees the
same moment, pauses and seeks included, and each display's **Audio range** sets how far its sound
carries, so the next room stays quiet.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/images/nova-display-living-room.jpg" width="900" alt="Render of friends on a couch watching a Nova Display wall screen in a Minecraft living room"></div>

---

## Features

- **Tabbed display menu.** Playback, Queue, Access & sync, Advanced, Owner and Coming soon tabs,
  with a search box that filters settings as you type.
- **Video queue.** Line up videos per display, from the menu or with `/display queue`, and skip or
  remove entries from the Queue tab.
- **Loop, Powered and Audio range.** Replay a video, switch a display off without losing its place,
  and set how far its audio carries, separately from render distance.
- **Sync Groups.** Link two neighboring displays so playback, seeking and the queue stay in step
  on both.
- **Server Staff access.** A moderation tier the display's owner can't override.
- **Admin screen.** `/display admin` lists every display on the server, with remote power, loop and
  delete controls.
- **Drop-in upgrade.** Worlds, configs and permission nodes from Dream Displays keep working.

Nova Display scales up to a full night out. Line up the evening's videos in the queue, link a
second screen beside it with a Sync Group, keep the main screen in staff hands with **Server Staff**
access, or set a lobby screen to **Broadcast** so nobody can pause it.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/images/nova-display-cinema.jpg" width="900" alt="Render of a Minecraft cinema with a full audience in front of a large Nova Display screen"></div>

## Supported sources

Paste a link and Nova Display streams it, with selectable quality (auto, or a fixed resolution)
and, for YouTube, a choice of audio language.

| | Source | What's supported |
|---|---|---|
| <img src="https://cdn.simpleicons.org/youtube" width="32" height="32" alt="YouTube"> | **YouTube** | Videos and livestreams, with audio-language selection |
| <img src="https://cdn.simpleicons.org/twitch" width="32" height="32" alt="Twitch"> | **Twitch** | Channels, VODs and clips |
| <img src="https://cdn.simpleicons.org/kick" width="32" height="32" alt="Kick"> | **Kick** | Channels and VODs |
| <img src="https://cdn.simpleicons.org/bilibili" width="32" height="32" alt="Bilibili"> | **Bilibili** | Videos, live rooms and `b23.tv` short links |
| <img src="https://cdn.simpleicons.org/vimeo" width="32" height="32" alt="Vimeo"> | **Vimeo** | Videos |
| <img src="https://cdn.simpleicons.org/googledrive" width="28" height="28" alt="Google Drive"><br><img src="https://cdn.simpleicons.org/dropbox" width="28" height="28" alt="Dropbox"><br><img src="https://cdn.simpleicons.org/imgur" width="28" height="28" alt="Imgur"> | **Direct links** | Raw video files or streaming manifests, including recognized Google Drive, Dropbox and Imgur (`.gifv`) share links |
| <img src="https://cdn.simpleicons.org/googlechrome" width="32" height="32" alt="Web"> | **Anything else** | Passed to the extractor chain as a best-effort fallback |

The supported sources are the same as in Dream Displays.

## Getting started

| | |
|---|---|
| **Client loaders** | Fabric, NeoForge, Forge |
| **Server** | Paper or Folia plugin, or the mod's own server side on Fabric / NeoForge / Forge |
| **Minecraft** | `26.3` is the main target; `1.18.2`, `1.19.4`, `1.20.1`, `1.21.1`, `1.21.11`, `26.1.2`, `26.2` and `26.4` are also built |
| **Java** | `17` up to `1.20.1`, `21` for the `1.21.x` targets, `25` for `26.x` |
| **Fabric requirements** | Fabric Loader 0.19 or newer + Fabric API |

Every feature works the same whichever client and server combination you run.

The Paper plugin runs on Paper 1.20.1 and newer since 1.0.1
([#106](https://github.com/ArtelTroyard/nova-display/issues/106)). On a Fabric 1.18.2 dedicated
server, use the full Fabric API jar from Modrinth or CurseForge
([#107](https://github.com/ArtelTroyard/nova-display/issues/107)).

1. Install the jar for your loader and Minecraft version on the client, and the plugin or mod on the
   server.
2. Build a flat wall from **black concrete** (slabs and stairs of it count too).
3. Hold a **diamond axe**: left-click one corner, right-click the opposite corner.
4. Look at it and run `/display create`.
5. **Sneak + right-click** the display to open its menu, then paste a link into the search box.

Picking the right file, upgrading from Dream Displays and server setup are covered in the
**[wiki](https://github.com/ArtelTroyard/nova-display/wiki)**.

### Using shader packs

Nova Display is meant to work with shader packs, but there are too many packs, versions and settings
for us to test them all. A pack may change how displays or the world around them look.

**If you see flashing, turn the shader pack off right away, or run `/display off` to hide all displays
for yourself.** Rapid flashing can be unsafe for people with photosensitive epilepsy. Then please
[report it](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md) with the
shader pack's name and version, and a video if you already have one, so we can look into a fix. Don't
bring flashing back just to record it. The wiki lists
[what else helps](https://github.com/ArtelTroyard/nova-display/wiki/Reporting-Bugs#shader-pack-problems).

## What's new compared with Dream Displays

| Area | Dream Displays | Nova Display |
|---|---|---|
| Display menu | One settings panel: quality, brightness, 3D audio, playback mode, access | Six tabs with Loop, Powered and Audio range rows, a queue list, Sync Group controls, and a search box that filters rows as you type |
| Playback | One video at a time, set-and-replace | Per-display video queue: a "+" on any search result queues it, or use `/display queue` |
| Looping | No loop control | Loop toggle, off by default, auto-locked during live streams |
| Multi-screen setups | Each display is standalone | Sync Groups link adjacent displays so playback mirrors across them |
| Server administration | Must stand at a display to manage it | Server-wide Admin screen (`/display admin`) to view/power/loop/delete any display remotely |
| Access control | Owner, region members, or locked | Adds a Server Staff tier for moderation that the owner can't override |
| Audio | Tied to render distance | Independent per-display audio range |
| On/off | No concept of "off" short of deleting | Powered switch that pauses without losing playback position |

### The display menu
The display menu has six tabs. **Playback** holds the video preview, with Quality and
Loop above it, plus search and suggestions. **Queue** lists what plays next. **Access & sync** holds Playback mode,
Access and the Sync Group. **Advanced** holds Brightness, Powered, 3D audio and Audio range.
**Owner** holds Report, Unlink and Delete, and **Coming soon** previews planned features. A **search box**
at the end of the tab row filters the rows as you type and marks other tabs that match.

The pictures below are UI renders, design mockups rather than in-game screenshots. Videos and
names in them are examples.

#### Playback tab
The video preview with play / pause, seek bar and volume, search and suggestion cards, and the
Loop and Quality settings.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-playback-render.png" width="760" alt="UI render of the Playback tab"></div>

*The Playback tab (UI render)*

---

#### Queue tab
The videos lined up to play next, with a remove button on each entry and **Skip**.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-queue-render.png" width="760" alt="UI render of the Queue tab"></div>

*The Queue tab (UI render)*

---

#### Access & sync tab
Playback mode (Local, Synced or Broadcast), Access (who may control the display) and the Sync
Group, with the linked display and a **Remove sync** button.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-access-render.png" width="760" alt="UI render of the Access &amp; sync tab"></div>

*The Access & sync tab (UI render)*

---

#### Advanced tab
Brightness, Powered, 3D audio and Audio range, with a sidebar to jump between them.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-advanced-render.png" width="760" alt="UI render of the Advanced tab"></div>

*The Advanced tab (UI render)*

---

#### Owner tab
**Report** sends the display's details to the server's own Discord channel; it's off, and hidden, until
the server's admin sets that up. **Unlink** shows while the display is linked, and
**Delete** removes it (owner or staff only).

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-owner-render.png" width="760" alt="UI render of the Owner tab"></div>

*The Owner tab (UI render)*

---

#### Coming soon tab
Features planned for a later release, each marked **COMING SOON**. They aren't in this version yet.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-coming-soon-render.png" width="760" alt="UI render of the Coming soon tab"></div>

*The Coming soon tab (UI render)*

---

### Queue & playback controls
- **Video queue:** queue videos to play after the current one, per display. In the menu, the small
  **+** on a search result or suggestion card adds it to the queue (clicking the card itself still
  plays it right away). The menu's Queue tab lists the queue, with a remove button on each entry
  and **Skip**; `/display queue` adds, removes, skips, clears and lists.
- **Loop toggle:** replays a display's video from the start instead of stopping at the end.
  Defaults to **off** for new displays, and is automatically locked (forced off, non-editable)
  while a display is playing a live stream.
- **Powered switch:** turns a display on or off without losing its place in the video.
- **Per-display audio range:** sets the maximum distance in blocks a display's audio can be heard at,
  independently of its visual render distance.

### Sync Groups
Link two **physically adjacent** displays (touching, or separated by a single wall block) into a
Sync Group. Playback, seeking, video changes and the video queue all mirror across both screens,
and the displays share one playback mode (linking sets both to Synced), Loop and Audio range. Your own
volume, quality and brightness also apply to both. Access rules stay separate. The menu's
Access & sync tab shows the linked display and has a **Remove sync** button; the Owner tab has one too.

**Current limit:** displays that are further apart, or in different worlds, can't be linked, and staff
can't get around that. It stays this way until linking has proven stable over a longer time.

### Access modes
Nova Display adds a **Server Staff** level to the access modes. The display's owner can always
manage it, except under Server Staff.

| Access mode | Who can control the display |
|---|---|
| Everyone | Any player |
| Region members | Paper servers with the separate WorldGuard plugin only: owners and members of the WorldGuard region the display stands in. Nova Display doesn't need WorldGuard |
| Locked | Only the display's owner and server staff |
| Server Staff | Only players with the staff permission. This **deliberately locks out the owner**, so staff can moderate a display while its owner is away. Only staff can switch it back. |

### Admin screen (`/display admin`)
An operator-only screen that lists every display on the server with its name, owner, Sync Group
partner, world, coordinates, playback mode and video link. Each row can switch the display on or off, toggle loop
or delete it, and **Enable all** / **Disable all** switch every display at once. You don't need to
be near a display to manage it.

<div align="center"><img src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/admin-render.png" width="760" alt="UI render of the Nova Display Admin screen"></div>

*The Admin screen (UI render, not an in-game screenshot). Owners, coordinates and links are
examples.*

## Commands

Every command starts with `/display` and works the same on Fabric, NeoForge, Forge, Paper and Folia. How to read them:

- `<display>` is `this` (the display you're looking at) or a display's name or id. A name or id needs the `novadisplay.remote` permission (operators by default).
- `<...>` is required, `[...]` is optional, and `a|b` means type one of them.
- `[lang]` is an optional two-letter audio language, such as `en` or `de`.

### Build and manage

- `/display create`: Turns your selection into a display. Select first with the diamond axe: left-click one corner, right-click the other.
- `/display video <display> <url> [lang]`: Sets what a display plays.
- `/display name <display> [name]`: Gives a display a short name to use instead of its id (letters, numbers, `_` and `-`, up to 32). Leave out the name to see the current one.
- `/display info <display>`: Shows a display's details.
- `/display delete <display>`: Deletes a display.
- `/display list [page]`: Lists every display, 10 per page.
- `/display list mine|sync [page]`: Lists only your displays, or only synced ones.
- `/display list world|owner <name> [page]`: Lists only the displays in one world, or owned by one player.

### Playback

- `/display loop <display> [on|off]`: Replays the video from the start when it ends.
- `/display power <display> [on|off]`: Turns a display on or off.
- `/display audiorange <display> [blocks|auto]`: How far the sound carries, 8 to 128 blocks. `auto` uses each player's own setting.
- `/display schedule <display> play|pause <time>`: Plays or pauses at a time of day. Time is `HH:mm` or `HH:mm:ss` on a 24-hour clock, in your own time zone.
- `/display schedule <display> cancel`: Cancels the scheduled play or pause.

Leave out the last part of `loop`, `power`, `audiorange` or `schedule` to see the current setting.

### Queue

- `/display queue <display> add <url> [lang]`: Adds a video to play after the current one.
- `/display queue <display> list`: Shows the queue, numbered from 1.
- `/display queue <display> remove <number>`: Removes one video, by its number in the list.
- `/display queue <display> skip`: Skips to the next video.
- `/display queue <display> clear`: Empties the queue.

### Sync Groups

- `/display link <display> <other>`: Links two displays so they play in sync. They must touch or have one block between them, for staff too. `<other>` is the second display's name or id.
- `/display unlink <display>`: Takes a display out of its Sync Group.

### Showing or hiding displays

- `/display off [player]`: Hides all displays for you, or for the named player.
- `/display on [player]`: Shows them again.

### Fullscreen broadcasts

- `/display fullscreen start id <display> <options>`: Shows what a display is playing over players' whole screen.
- `/display fullscreen start url <url> <options>`: Same, for a link with no display.
- `/display fullscreen stop <id>|all`: Stops one broadcast, or all of them. The id is shown when the broadcast starts.
- `/display fullscreen list`: Lists running broadcasts.

A broadcast needs `target` or `radius` (or `server` on a network). Add options in this order:

- `server <name>|global`: another server on the network, or all of them
- `target <players>`: player names split by commas, or `@a`, `@p`, `@r`, `@s`
- `radius <blocks> [x y z]`: everyone near you, or near a point
- `mode standard|immersive`: whole screen, or 90% of it
- `forced`: players can't close it
- `transient`: not restored after a restart
- `volume <0-200>`: loudness
- `looped`: starts over when the video ends
- `quality <auto|360|480|720|1080>`: picture quality cap

Example: `/display fullscreen start id this target @a forced`

### Staff

- `/display admin`: Opens the Admin screen with every display on the server.
- `/display stats`: Shows which Nova Display versions online players use.
- `/display reload`: Reloads the config.
- `/display help`: Shows the command list in game.

## Permissions

Permission nodes use the `novadisplay.` prefix. Nova Display 1.0.0 and Dream Displays used `dreamdisplays.`: grants on those old nodes still work, so existing permission setups carry over. On Paper, if you granted the wildcard `dreamdisplays.*`, also grant `novadisplay.*`. Move old grants to `novadisplay.` when convenient; the old names will be dropped in a later release.

Without a permissions plugin such as LuckPerms, each node falls back to "everyone" or "operators". On Fabric, NeoForge and Forge "operators" means op level 2; on Paper it is the server's default for ops.

**Everyone by default**

- `novadisplay.create`: `create`
- `novadisplay.video`: `video`, `queue`
- `novadisplay.name`: `name`
- `novadisplay.info`: `info`
- `novadisplay.delete`: `delete` on your own displays
- `novadisplay.lock`: `loop`, `power`, `audiorange`, `link`, `unlink`
- `novadisplay.schedule`: `schedule`
- No node: `help`, and `on` / `off` for yourself

**Operators by default**

- `novadisplay.remote`: use a name or id instead of `this`
- `novadisplay.delete.others`: `admin`, and `delete` on anyone's display
- `novadisplay.name.others`: rename anyone's display
- `novadisplay.schedule.others`: schedule on anyone's display
- `novadisplay.toggle.others`: `on` / `off` for another player
- `novadisplay.list`: `list`
- `novadisplay.stats`: `stats`
- `novadisplay.reload`: `reload`
- `novadisplay.fullscreen.start`: `fullscreen start`
- `novadisplay.fullscreen.stop`: `fullscreen stop`
- `novadisplay.fullscreen.list`: `fullscreen list`
- `novadisplay.fullscreen.network`: the `server` option

`loop`, `power`, `audiorange`, `link` and `unlink` only change displays you own, unless you have `novadisplay.delete.others`.

## Roadmap

Follow every task with its status, priority and target date on the
**[project board](https://github.com/users/ArtelTroyard/projects/3)**. 1.0.0 passed its
[live server test](https://github.com/ArtelTroyard/nova-display/issues/32) on December 11, 2026.
The fixes below come from that test and earlier reports.

- **1.0.1**, the bug-fix patch: released Wednesday, December 23, 2026, after alpha builds from December 14. Its GitHub files were replaced on December 24 with a hotfix for rapid screen flashing with shader packs
- **1.0.2**, a follow-up patch: target Friday, January 8, 2027, or earlier if it is ready. Its test builds are on the [releases page](https://github.com/ArtelTroyard/nova-display/releases)
- **Planned features**: everything for later. A feature gets a version number once it's picked for a release

Version numbers are X.Y.Z, based on [SemVer](https://semver.org):

- **X** changes for a big overhaul, or when something old stops working
- **Y** changes when players or server owners can do something they couldn't do before
- **Z** changes for fixes, and for tweaks or moves of things that already exist

Test builds end in `-beta.N`. After 1.0.2, a hotfix for a full release adds a fourth number, such as X.Y.Z.1.

Every Nova Display update is listed in the [changelog](https://github.com/ArtelTroyard/nova-display/blob/main/CHANGELOG.md). The last few
Dream Displays updates, which Nova Display was built from, are kept separately in the
[Dream Displays update history](https://github.com/ArtelTroyard/nova-display/blob/main/docs/dream-displays-changelog.md).

**In 1.0.0** (December 11, 2026)

| Change | What it did |
|---|---|
| [#3](https://github.com/ArtelTroyard/nova-display/issues/3), [#7](https://github.com/ArtelTroyard/nova-display/pull/7) | Added the Nova Display settings, including the queue limits, to the generated `config.toml` |
| [#6](https://github.com/ArtelTroyard/nova-display/pull/6) | Removed bStats usage statistics from the Paper / Folia plugin |
| [#9](https://github.com/ArtelTroyard/nova-display/pull/9) | Added the AI disclosure to this page |
| [#16](https://github.com/ArtelTroyard/nova-display/issues/16) | The tabbed display menu: four tabs, the queue list with Skip, and Remove sync |

**In 1.0.1** (December 23, 2026)

| Issue | What it fixes |
|---|---|
| [#1](https://github.com/ArtelTroyard/nova-display/issues/1) | Short or newly uploaded videos can freeze past their end |
| [#5](https://github.com/ArtelTroyard/nova-display/issues/5) | Restore the native video decoder for Intel Macs |
| [#30](https://github.com/ArtelTroyard/nova-display/issues/30) | `/display list mine` and `list sync` ignore the page number on Fabric, NeoForge and Forge |
| [#31](https://github.com/ArtelTroyard/nova-display/issues/31) | The in-game `/display help` shows the wrong command syntax |
| [#36](https://github.com/ArtelTroyard/nova-display/issues/36) | Move the internal `dreamdisplays` folders and permission names to Nova's own, with an automatic migration |
| [#37](https://github.com/ArtelTroyard/nova-display/issues/37) | Audio range has no effect while 3D audio is on |
| [#39](https://github.com/ArtelTroyard/nova-display/issues/39) | Linked displays don't follow pause or power, and locked displays refuse a sync |
| [#40](https://github.com/ArtelTroyard/nova-display/issues/40) | A synced display starts a new video at the previous video's time |
| [#48](https://github.com/ArtelTroyard/nova-display/issues/48) | A second Sync Group sometimes doesn't stay in sync |
| [#122](https://github.com/ArtelTroyard/nova-display/issues/122) to [#131](https://github.com/ArtelTroyard/nova-display/issues/131) | The display menu doesn't match the renders, plus menu bugs: the Queue, Admin switches, Broadcast Access and powered-off displays playing audio |
| [#41](https://github.com/ArtelTroyard/nova-display/issues/41) | The Up next row overflows the menu (it now has its own Queue tab) |
| [#136](https://github.com/ArtelTroyard/nova-display/issues/136) | Video search is missing from the Playback tab at large GUI scales |
| [#139](https://github.com/ArtelTroyard/nova-display/issues/139) | A synced display freezes or keeps reopening the stream |
| [#140](https://github.com/ArtelTroyard/nova-display/issues/140) | The Everyone access level is missing |
| [#101](https://github.com/ArtelTroyard/nova-display/issues/101) | The server remembers display owners' names, so the Admin screen's owner column is never blank |
| [#141](https://github.com/ArtelTroyard/nova-display/issues/141) | Loop and Quality are hard to reach on the Playback tab (now next to the Preview title) |
| [#147](https://github.com/ArtelTroyard/nova-display/issues/147) | YouTube videos stall, or stop and start over about every minute |
| [#148](https://github.com/ArtelTroyard/nova-display/issues/148) | Private, removed or age-restricted YouTube videos don't say why they can't play |
| [#149](https://github.com/ArtelTroyard/nova-display/issues/149) | Sync Groups don't share the playback mode, volume, quality, brightness, Loop, Audio range or the Admin screen's switches |
| [#150](https://github.com/ArtelTroyard/nova-display/issues/150) | The volume slider doesn't show its level as a number |
| [#157](https://github.com/ArtelTroyard/nova-display/pull/157) | A display that fails to load now says **Failed to load** on screen, and a video that hasn't started after a minute counts as failed instead of loading forever |

The December 23 release replaces the earlier alpha builds. If one of these still happens on 1.0.1, please say so on its issue.

1.0.1 also brought the redesigned display menu, the Nova Display branding pass ([#82](https://github.com/ArtelTroyard/nova-display/issues/82)) with the new logo, mod icon and page artwork, the Paper 1.20.1 fix ([#106](https://github.com/ArtelTroyard/nova-display/issues/106)), complete translations in 11 more languages, and the fixes from its own live test: picture-in-picture no longer opens by itself, and Windows keeps its faster video decoder after an update. The [changelog](https://github.com/ArtelTroyard/nova-display/blob/main/CHANGELOG.md) has the full list.

**Fixes for 1.0.2**

| Issue | What it fixes |
|---|---|
| [#2](https://github.com/ArtelTroyard/nova-display/issues/2) | YouTube "station" streams stutter more than normal live streams (needs a reproduction) |
| [#50](https://github.com/ArtelTroyard/nova-display/issues/50) | The video picker's scrollbar jumps while dragging |
| [#38](https://github.com/ArtelTroyard/nova-display/issues/38) | Enable all on the Admin screen doesn't restart displays that were playing |
| [#100](https://github.com/ArtelTroyard/nova-display/issues/100) | A black screen shows at the end of a looping video before it restarts |
| [#137](https://github.com/ArtelTroyard/nova-display/issues/137) | Hover info panels don't show in game |
| [#42](https://github.com/ArtelTroyard/nova-display/issues/42) | Long hover hints run off the screen (can only be checked once #137 is fixed) |
| [#179](https://github.com/ArtelTroyard/nova-display/issues/179) | `/display video`, `loop` and `audiorange` don't change the linked display |
| [#180](https://github.com/ArtelTroyard/nova-display/issues/180) | Linked displays show slightly different pictures while paused |
| [#181](https://github.com/ArtelTroyard/nova-display/issues/181) | The menu preview shows a slightly later picture than the display while paused |
| [#175](https://github.com/ArtelTroyard/nova-display/issues/175) | The pop-out close and resize buttons are hard to see on some videos |
| [#183](https://github.com/ArtelTroyard/nova-display/issues/183) | One YouTube cut-off can use up all the recovery tries |
| [#184](https://github.com/ArtelTroyard/nova-display/issues/184) | Displays seem missing if the old database can't be renamed during the update to 1.0.1 |
| [#185](https://github.com/ArtelTroyard/nova-display/issues/185) | Old `dreamdisplays.*` wildcard grants may not work on Paper |
| [#189](https://github.com/ArtelTroyard/nova-display/issues/189) | Regular players can't link their own displays |
| [#190](https://github.com/ArtelTroyard/nova-display/issues/190) | The Queue tab's hint shows a command that doesn't work |
| [#192](https://github.com/ArtelTroyard/nova-display/issues/192) | A display seen for the first time can stay on its loading bar |
| [#197](https://github.com/ArtelTroyard/nova-display/issues/197) | Controls stay active after a player loses staff rights, and the display goes out of sync for them |

1.0.2 also makes the Admin screen and menu easier to use:

| Issue | What it adds |
|---|---|
| [#43](https://github.com/ArtelTroyard/nova-display/issues/43) | Clickable rows on the Admin screen (display names and working switches are already in 1.0.1) |
| [#102](https://github.com/ArtelTroyard/nova-display/issues/102) | Open a display's details from the Admin screen |
| [#12](https://github.com/ArtelTroyard/nova-display/issues/12) | Server-wide lockout: one switch that stops non-staff players from placing or changing displays |
| [#138](https://github.com/ArtelTroyard/nova-display/issues/138) | Turn the server-wide lockout for display changes on or off from the Admin screen |
| [#46](https://github.com/ArtelTroyard/nova-display/issues/46) | Video titles in the queue list |
| [#163](https://github.com/ArtelTroyard/nova-display/issues/163) | Audio range by exact number with a softer fade, and correct 3D audio for displays behind you |
| [#142](https://github.com/ArtelTroyard/nova-display/issues/142) | Show the full video title when hovering a search result |
| [#143](https://github.com/ArtelTroyard/nova-display/issues/143) | A tip when adding to the queue while Loop is on |
| [#194](https://github.com/ArtelTroyard/nova-display/issues/194) | A clearer Report button, or none: whether to explain it better, extend it or remove it |

**Planned features** (no version numbers yet, and the list can change)

*Higher priority*

| Issue | What it adds |
|---|---|
| [#79](https://github.com/ArtelTroyard/nova-display/issues/79) | Mod Menu becomes a required dependency on Fabric |
| [#53](https://github.com/ArtelTroyard/nova-display/issues/53) | A now-playing card when you look at a display |
| [#54](https://github.com/ArtelTroyard/nova-display/issues/54) | Favorites and history in the video picker |
| [#55](https://github.com/ArtelTroyard/nova-display/issues/55) | A mute-nearest keybind and a master Nova volume |
| [#11](https://github.com/ArtelTroyard/nova-display/issues/11) | Open the Admin screen from Mod Menu (operators only) |
| [#61](https://github.com/ArtelTroyard/nova-display/issues/61) | Search, filters and teleport on the Admin screen |
| [#63](https://github.com/ArtelTroyard/nova-display/issues/63) | Control a display's queue from the Admin screen |
| [#103](https://github.com/ArtelTroyard/nova-display/issues/103) | Server-wide video controls on the Admin screen |
| [#52](https://github.com/ArtelTroyard/nova-display/issues/52) | Shuffle and repeat-all for the queue (playlist links are planned for 1.0.2) |
| [#60](https://github.com/ArtelTroyard/nova-display/issues/60) | An activity log for staff |

*Ideas*

| Issue | What it adds |
|---|---|
| [#44](https://github.com/ArtelTroyard/nova-display/issues/44) | Powering a display off resets its player instead of only pausing it |
| [#47](https://github.com/ArtelTroyard/nova-display/issues/47) | A refreshed loading bar, error screen and menu header (the menu header and loading bar are done in 1.0.1) |
| [#158](https://github.com/ArtelTroyard/nova-display/issues/158) | Playback tab controls that match the UI renders |
| [#45](https://github.com/ArtelTroyard/nova-display/issues/45) | Owners can whitelist players on a Locked display |
| [#10](https://github.com/ArtelTroyard/nova-display/issues/10) | UI color presets |
| [#59](https://github.com/ArtelTroyard/nova-display/issues/59) | An idle screen when nothing is playing |
| [#71](https://github.com/ArtelTroyard/nova-display/issues/71) | `/display` commands from command blocks |
| [#56](https://github.com/ArtelTroyard/nova-display/issues/56) | Vote to skip a video |
| [#57](https://github.com/ArtelTroyard/nova-display/issues/57) | Players can request videos for a display |
| [#62](https://github.com/ArtelTroyard/nova-display/issues/62) | Staff can temporarily restrict a player from displays |
| [#64](https://github.com/ArtelTroyard/nova-display/issues/64) | An in-game report inbox |
| [#67](https://github.com/ArtelTroyard/nova-display/issues/67) | Staff can preview a display from the Admin screen |
| [#72](https://github.com/ArtelTroyard/nova-display/issues/72) | Developer API events |
| [#74](https://github.com/ArtelTroyard/nova-display/issues/74) | Pause decoding when nobody can see a display |
| [#75](https://github.com/ArtelTroyard/nova-display/issues/75) | Lower video quality for far-away displays |
| [#76](https://github.com/ArtelTroyard/nova-display/issues/76) | Preload the next queued video for a gapless queue |
| [#83](https://github.com/ArtelTroyard/nova-display/issues/83) | Displays turn themselves off after sitting idle, and resume when a player comes back |

*Stretch goals*

| Issue | What it adds |
|---|---|
| [#65](https://github.com/ArtelTroyard/nova-display/issues/65) | Transfer a display to another owner |
| [#66](https://github.com/ArtelTroyard/nova-display/issues/66) | Limits for video length and livestreams |
| [#70](https://github.com/ArtelTroyard/nova-display/issues/70) | Display setting presets |
| [#78](https://github.com/ArtelTroyard/nova-display/issues/78) | A debug overlay for displays |

*Audio and file size*

| Issue | What it adds |
|---|---|
| [#169](https://github.com/ArtelTroyard/nova-display/issues/169) | An Advanced 3D audio level that sounds clearly better than today's |
| [#167](https://github.com/ArtelTroyard/nova-display/issues/167) | Walls and doors that block a display's sound, depending on the material |
| [#151](https://github.com/ArtelTroyard/nova-display/issues/151) | A smaller mod file |

*Large*

| Issue | What it adds |
|---|---|
| [#69](https://github.com/ArtelTroyard/nova-display/issues/69) | Bigger Sync Groups and video walls |
| [#77](https://github.com/ArtelTroyard/nova-display/issues/77) | One shared decoder for synced displays |
| [#58](https://github.com/ArtelTroyard/nova-display/issues/58) | Captions under the screen |
| [#73](https://github.com/ArtelTroyard/nova-display/issues/73) | Floor and ceiling screens |
| [#13](https://github.com/ArtelTroyard/nova-display/issues/13) | Sound from more than two points per display, so the planned add-on [Nova Audio](https://github.com/ArtelTroyard/nova-audio) can add speakers you place in the world (normal audio stays as it is) |

*Bigger work that needs a lot of testing*

| Issue | What it adds |
|---|---|
| [#91](https://github.com/ArtelTroyard/nova-display/issues/91) | Theater mode: anyone who clicks a theater display can watch it fullscreen, and the show runs from a separate controller |
| [#84](https://github.com/ArtelTroyard/nova-display/issues/84) | Venue Mode for staff-run events |
| [#85](https://github.com/ArtelTroyard/nova-display/issues/85) | Curated server channels |
| [#87](https://github.com/ArtelTroyard/nova-display/issues/87) | World-aware media scenes (design first) |
| [#88](https://github.com/ArtelTroyard/nova-display/issues/88) | Angled screens |
| [#89](https://github.com/ArtelTroyard/nova-display/issues/89) | Audio zones and acoustic profiles for venues |
| [#90](https://github.com/ArtelTroyard/nova-display/issues/90) | Staff can flag a display with a content warning |

Have an idea or found a bug? See [Reporting bugs](https://github.com/ArtelTroyard/nova-display#reporting-bugs).

## Reporting bugs

Found a problem? Report it on the **[Nova Display issue tracker](https://github.com/ArtelTroyard/nova-display/issues)**
([open a bug report](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md)), not on the original Dream Displays project, and not in CurseForge
comments, where it's easy to miss. Please include:

- your mod loader (Fabric / NeoForge / Forge / Paper / Folia), Minecraft version and Nova Display version
- the **client** `logs/latest.log`, plus the server log if it involves commands, syncing or the Admin screen
- the video link, if it's about playback, and what you expected to happen
- the shader pack and its version, plus your Iris, Oculus or OptiFine version, if you use shaders

## AI disclosure

Nova Display is developed with help from AI tools, mainly Anthropic's Claude, which is used to
write and review code, documentation and release notes. ArtelTroyard reviews every change and
hand-tests builds on a live server and client before they are released.

This covers the Nova Display rework. It is noted here so you can decide for yourself whether that
matters to you; bug reports are welcome either way.

## Credits & attribution

**Dream Displays** was created by **[arnodoelinger](https://github.com/arnodoelinger/dreamdisplays)**:
the original mod, its concept and base architecture, its original branding and its community. The
original Dream Displays renders and screenshots are credited to
**[@WHYSUMI](https://namemc.com/profile/WHYSUMI.1)**.

This repository, **[ArtelTroyard/nova-display](https://github.com/ArtelTroyard/nova-display)**, is a
fork released as **Nova Display**. Only the rework found here (the new features, UI and commands
described above) and the Nova Display name, logo and red theme are the work of **ArtelTroyard**. Everything else belongs to arnodoelinger
and the original Dream Displays project and contributors. Both are licensed under
[LGPL-3.0](https://www.gnu.org/licenses/lgpl-3.0.en.html#license-text).

The full list of credits is on the **[Credits](https://github.com/ArtelTroyard/nova-display/wiki/Credits)** wiki page.

Since 1.0.1 the mod uses its own `novadisplay` id for its data and config folders and permission
nodes. It moves the old `dreamdisplays` folders over on first start and still honors the old
permission nodes, so worlds and servers that ran Dream Displays keep working when they switch.

Links for the original mod and its creator. Please don't report Nova Display bugs there, since
those channels belong to the original project.

- Discord: https://discord.com/invite/uwMMZ2KWk6
- Modrinth: https://modrinth.com/plugin/dreamdisplays
- CurseForge: https://www.curseforge.com/minecraft/mc-mods/dreamdisplays
- Ko-fi (support the original creator): https://ko-fi.com/arnodoelinger

If you hit a problem with Nova Display specifically, please open an issue on
[ArtelTroyard/nova-display](https://github.com/ArtelTroyard/nova-display/issues) instead.

## Build status

What has been checked, by this repo's own GitHub Actions workflows and by hand:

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
| A real Fabric 26.3 client starts with the mod; Nova Display initializes (native decoder, FFmpeg) | Pass |
| Playing on a real client on a live Fabric 26.3 server: the display menu, the Admin screen, video playback ([#32](https://github.com/ArtelTroyard/nova-display/issues/32), 1.0.0, December 11, 2026) | Pass, with known issues |
| The same with 1.0.1: the display menu, the Admin screen, video playback, linked displays (December 22 and 23, 2026) | Pass, with known issues |

The bugs still open after the live tests are listed under
[Roadmap](https://github.com/ArtelTroyard/nova-display#roadmap), and
[Troubleshooting](https://github.com/ArtelTroyard/nova-display/wiki/Troubleshooting) has workarounds.

## For developers

The project builds one Minecraft version at a time via [Stonecutter](https://github.com/kikugie/stonecutter).
`versions.json`'s `active` field sets the default, and each entry in that file pins the loader, API
and toolchain versions for its Minecraft version. `versions/active.txt` selects a version locally
and is not tracked, so changing it affects only your own checkout.

The default is **26.3**, the version Nova Display is aimed at. Every other version in the list can
still be selected and keeps its version guards.

### Notes for the 26.3 default

The Nova Display code touches none of the APIs that moved at 26.2 or 26.3, because the new UI draws through
the existing `compat/` layer rather than Blaze3D or renderpearl directly. Two build settings to know
about:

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
| `1.21.11` | Unconfirmed (falls back to 15) |
| `26.1.2` | 84 |
| `26.2` | 88 |
| `26.3` | 97 |
| `26.4` | Unconfirmed (falls back to 15) |

## License

[LGPL-3.0](https://www.gnu.org/licenses/lgpl-3.0.en.html#license-text), same as the original Dream Displays project. See [LICENSE](LICENSE).
