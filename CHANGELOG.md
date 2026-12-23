# Nova Display 1.0.1 (Alpha build)

Released December 23, 2026 as an **alpha build**: its live server test is still going on. Back up
your world and server folders before updating, and report anything that breaks on the
[issue tracker](https://github.com/ArtelTroyard/nova-display/issues).

## Upgrading from 1.0.0

Nova Display now uses its own internal id, `novadisplay`, instead of the original mod's
`dreamdisplays` ([#36](https://github.com/ArtelTroyard/nova-display/issues/36)). Update the server
and every client together, and remove the old jar first: a 1.0.0 client can't use displays on a
1.0.1 server, and the other way around. A full server restart is needed (`/reload` isn't enough).

Nothing is lost. On first start Nova Display moves its folders and keeps your settings:

- Config: `config/dreamdisplays/` becomes `config/novadisplay/` (servers and clients)
- Displays: `<world>/dreamdisplays/dreamdisplays.db` becomes `<world>/novadisplay/novadisplay.db`
  (Fabric, NeoForge, Forge)
- Paper: the plugin is now called `NovaDisplay`, and `plugins/DreamDisplays/` becomes
  `plugins/NovaDisplay/`
- Permissions: the nodes are now `novadisplay.*`. Grants on the old `dreamdisplays.*` nodes still
  work, and a `config.toml` that lists the old default nodes switches to the new ones by itself.
  Move your LuckPerms grants to `novadisplay.*` when convenient; the old names will be dropped in a
  later release.
- The Velocity proxy plugin id is now `novadisplay-proxy`; update the proxy together with the
  servers.
- Access: 1.0.0 treated displays set to **Everyone** as **Server Staff**. Everyone is back in this
  build ([#140](https://github.com/ArtelTroyard/nova-display/issues/140)), and displays that still
  have their old setting return to it by themselves. A display that was changed while it showed
  Server Staff keeps Server Staff, and its owner can't switch it back: server staff can set it to
  Everyone again on the display menu's **Access & sync** tab.

## Fixed since the December 22 build

Found in the first live test. Update the server and the clients; the server needs a full restart
(`/reload` isn't enough). There are no config or database changes.

- Picture-in-picture only opens when you open it. It could still reopen by itself when you joined a
  server near a display that had it open earlier. If you leave a server with it open, open it again
  from the display menu after you rejoin
- Windows: updating Nova Display no longer turns off its faster video decoder. The new version
  couldn't replace the decoder file of the one before it, so videos fell back to a slower way of
  playing
- When a video fails to load, the menu now also shows the search strip, so you can pick another video
  right there. It used to show only the error each time you opened it
- The Admin screen shows each display's name, whether it's linked and with which display. The old
  "SYNCED" label only meant the playback mode, so it now reads "Playback: Synced". Its Delete buttons
  no longer cover the scrollbar, and the texts fit the panel
- The **Access & sync**, **Advanced** and **Coming soon** tabs use the same red panel as the other
  tabs, and the empty part of a slider is easier to see
- On the **Playback** tab, the Quality slider sits on the left with its text on the right
- Linked displays that loop the same short video no longer keep cutting each other off. Each one told
  the server to go back to the start whenever it looped, which made the other one jump ahead
- Displays that loop the same short video in sync now get back in step each time the video starts over.
  They could drift several seconds apart
- A video that has played to its end no longer sometimes sits on its last picture for about 3 seconds
  before it loops or stops
- Displays that start playing at the same moment no longer cause an error while saving the list of
  watched videos
- The menus and server messages are now fully translated in all 11 other languages: Belarusian,
  Chinese (Simplified), Czech, French, German, Hebrew, Italian, Polish, Russian, Spanish and
  Ukrainian. About 150 lines in each were missing and showed in English, and others still described
  older versions. Native speakers haven't checked them yet, so please report anything that reads wrong
- Chinese menu text now wraps onto the next line instead of being cut off
- The server's message files in the `lang` folder next to `config.toml` now update by themselves when
  the server starts or on `/display reload`. Messages you changed yourself are kept, and you no longer
  need to delete the folder. A new `.shipped.json` file in it keeps track of which messages are yours
- The "new version available" chat message now only announces full releases, like the arrow in the
  menu. It used to announce alpha and other test builds too
- Reminders that Nova Display needs an update are now red in chat. If a language file on the server
  is out of date and can't be updated, players who may use `/display reload` see a yellow message
  that says how to fix it

## New in the December 22 build

The December 22 build replaced the December 21 alpha files. If you already run that one, the server and every
client need the new files, and the server needs a full restart (`/reload` isn't enough). There are
no config or database changes.

- YouTube videos no longer stop and start over about every minute. YouTube now cuts some streams
  off after roughly 60 seconds; Nova Display checks for that before playing, asks for the video
  another way, and continues from where it stopped if a stream is still cut off
  ([#147](https://github.com/ArtelTroyard/nova-display/issues/147))
- A short looping video on a synced display no longer reloads during every loop
  ([#1](https://github.com/ArtelTroyard/nova-display/issues/1),
  [#139](https://github.com/ArtelTroyard/nova-display/issues/139))
- Private and age-restricted YouTube videos show their own reason right away, also after pressing
  Retry, instead of a general error or a minute of loading
  ([#148](https://github.com/ArtelTroyard/nova-display/issues/148))
- Linking two displays now sets both to **Synced**, and changing the playback mode on one changes
  the other, so pause and play work from either side. A pair that was linked earlier with two
  different modes is put right the next time someone plays, pauses, seeks or changes the mode
  ([#149](https://github.com/ArtelTroyard/nova-display/issues/149))
- Volume, mute, quality and brightness changed on one linked display also change on the other. They
  are still your own settings: other players keep theirs
  ([#149](https://github.com/ArtelTroyard/nova-display/issues/149))
- A picture-in-picture video closed with its own X stays closed. It used to open again by itself
  the next time its display loaded, for example when flying past it. One that was closed this way
  before updating can still open one last time
- The first video after installing no longer shows "Failed to load" while Nova Display is still
  downloading its video tools on a slow connection; the one-minute limit starts once they are ready
- **Quality** and **Loop** moved to the top of the **Playback** tab, next to the Preview title, so
  the tab no longer needs scrolling ([#141](https://github.com/ArtelTroyard/nova-display/issues/141))
- **3D audio** is now simply **Off** or **On**. Enhanced and Advanced did exactly the same thing; an
  Advanced level will return once it sounds different
  ([#169](https://github.com/ArtelTroyard/nova-display/issues/169))
- The **Owner** tab has an **Unlink display** button while a display is linked
- Paper: a display with no players nearby no longer costs the server anything. Its details used to be
  put together once a second, WorldGuard check included, even with nobody there to receive them
- Deleting a display now asks first, in the display menu and on the Admin screen. Deleting a linked
  display removes only that one and unlinks the other

## Client

### Improvements

- A display whose video fails to load now says **Failed to load** on the screen, with the reason
  and how to try again, instead of showing only a yellow bar on a blank screen
- A display that loads for a full minute without showing a picture now stops and counts as
  **Failed to load** (Timed out), instead of showing the loading bar forever. Open its menu to try
  again; paused time doesn't count
- The mod icon is now the official Nova Display logo
  ([#82](https://github.com/ArtelTroyard/nova-display/issues/82))
- Redesigned display menu with tabs: **Playback** (player, video search, Loop and Quality),
  **Queue** (Up next list with Skip and remove), **Access & sync**, **Advanced**, **Owner** and
  **Coming soon** (features planned for later releases). The search box sits at the end of the tab
  row, settings show what they do when you hover their name, and a credits footer links the
  original Dream Displays. The **Moderation** tab is now called **Owner**
  ([#122](https://github.com/ArtelTroyard/nova-display/issues/122),
  [#125](https://github.com/ArtelTroyard/nova-display/issues/125),
  [#128](https://github.com/ArtelTroyard/nova-display/issues/128),
  [#131](https://github.com/ArtelTroyard/nova-display/issues/131))
- Smaller icons on the menu's buttons ([#130](https://github.com/ArtelTroyard/nova-display/issues/130))
- The menu footer says **1.0.1 Alpha** for this build
  ([#129](https://github.com/ArtelTroyard/nova-display/issues/129))
- The volume slider shows the volume as a number while you hover or drag it
  ([#150](https://github.com/ArtelTroyard/nova-display/issues/150))
- A private, removed, age-restricted, members-only or region-blocked YouTube video now says why it
  can't play instead of showing a general error
  ([#148](https://github.com/ArtelTroyard/nova-display/issues/148))

### Fixes

- Intel Macs get the native video decoder again, built from FFmpeg in CI now that Homebrew no
  longer ships Intel Mac builds ([#5](https://github.com/ArtelTroyard/nova-display/issues/5))
- The Audio range setting now works while 3D audio is on: sound fades out near the edge of the
  range and stops beyond it
  ([#37](https://github.com/ArtelTroyard/nova-display/issues/37))
- The **Up next** list has its own **Queue** tab, so it no longer spills past the bottom of the
  menu ([#41](https://github.com/ArtelTroyard/nova-display/issues/41))
- Video search is back on the **Playback** tab at every GUI scale
  ([#136](https://github.com/ArtelTroyard/nova-display/issues/136))
- The Admin screen's switches show as switches again instead of blank white boxes
  ([#123](https://github.com/ArtelTroyard/nova-display/issues/123))
- A YouTube stream that the video host keeps cutting short is retried in smaller pieces, and if
  that keeps failing the video link is fetched again, instead of the video stalling and restarting
  over and over. These failures are now logged as warnings
  ([#147](https://github.com/ArtelTroyard/nova-display/issues/147))
- A synced display playing a long video no longer freezes and keeps reopening the stream: repeated
  time corrections back off, and seek-bar previews load one at a time
  ([#139](https://github.com/ArtelTroyard/nova-display/issues/139))
- A synced display starts a new video from the beginning, also when the same link is pasted
  again, instead of at the previous video's time
  ([#40](https://github.com/ArtelTroyard/nova-display/issues/40))
- A video that gets stuck on its last frame (seen with short, newly uploaded videos) now ends,
  and loops or stops as set, within a few seconds instead of freezing for half a minute. A video
  that stops mid-play restarts after 15 seconds instead of 45, and both leave a warning in the
  client log ([#1](https://github.com/ArtelTroyard/nova-display/issues/1))

## Server

### Fixes

- A display's queue moves on to the next video in Local mode too. Broadcast displays always loop,
  so their queue only moves with **Skip** ([#124](https://github.com/ArtelTroyard/nova-display/issues/124))
- Owners and Server Staff can change a Broadcast display's Access setting
  ([#126](https://github.com/ArtelTroyard/nova-display/issues/126))
- The **Everyone** access level is back
  ([#140](https://github.com/ArtelTroyard/nova-display/issues/140))
- A powered-off display stays off, without audio, after its video changes or it comes back into
  view ([#127](https://github.com/ArtelTroyard/nova-display/issues/127))
- The Admin screen always shows each display's owner by name
  ([#101](https://github.com/ArtelTroyard/nova-display/issues/101))
- Sync Groups also share Loop, Audio range and the Admin screen's Powered and Loop switches with
  the linked display ([#149](https://github.com/ArtelTroyard/nova-display/issues/149))
- Linked displays (Sync Groups) now follow pause, play, seek and power on/off, not only new
  videos ([#39](https://github.com/ArtelTroyard/nova-display/issues/39))
- Owners and Server Staff can link displays in Broadcast mode
  ([#39](https://github.com/ArtelTroyard/nova-display/issues/39))
- Newly linked displays start in step, and stay together after a pause or seek, instead of keeping
  an offset until the next video ([#48](https://github.com/ArtelTroyard/nova-display/issues/48))
- `/display list mine` and `/display list sync` show the requested page on Fabric, NeoForge and
  Forge ([#30](https://github.com/ArtelTroyard/nova-display/issues/30))
- `/display help` shows the correct syntax for `video`, `info`, `delete`, `list`, `schedule` and
  `fullscreen start` in every language ([#31](https://github.com/ArtelTroyard/nova-display/issues/31))

# Nova Display 1.0.0

Released December 11, 2026.

Nova Display is [ArtelTroyard](https://github.com/ArtelTroyard/nova-display)'s rework of
[Dream Displays](https://github.com/arnodoelinger/dreamdisplays) by arnodoelinger, and this is its
first release. The original
credits and the [LGPL-3.0](https://www.gnu.org/licenses/lgpl-3.0.en.html#license-text) license
carry over unchanged. Version numbers restart at 1.0.0. This entry covers everything changed since
the fork from Dream Displays 1.10.12. The original project's last few updates are kept
separately in [docs/dream-displays-changelog.md](docs/dream-displays-changelog.md).

## Highlights

- New name, logo and Nova red (#510000) interface
- A tabbed display menu: **Playback**, **Access & sync**, **Advanced** and **Moderation**, with a
  settings search that works across tabs
- **Video queue** per display: queue videos from search results, then skip or remove them from the
  menu or with `/display queue`
- **Sync Groups**: link two adjacent displays so playback, seeking, video changes and the queue
  stay in step
- **Loop**, **Powered** and **Audio range** controls on every display
- **Server Staff** access tier and a server-wide **Admin screen** (`/display admin`)
- Drop-in replacement: worlds, configs, permission nodes and servers that ran Dream Displays keep
  working (the internal `dreamdisplays` id is unchanged)
- Default build targets Minecraft **26.3** (Java 25); 1.18.2 through 26.4 remain supported

## Client

### Features

- Added the tabbed display menu:
  - **Playback**: video preview, search and suggestions, Quality, Brightness, Loop, Powered,
    3D audio, Audio range, and an **Up next** row with Skip and a shortcut to the queue
  - **Access & sync**: Playback mode and Access
  - **Advanced**: the display's queue (remove any entry, or Skip) and its Sync Group partner, with
    a **Remove sync** button. On a server that doesn't send these details yet, the tab says so and
    points to the chat commands
  - **Moderation**: Report and Delete as labeled rows
- Added a settings search in the tab strip that filters rows as you type and marks other tabs with
  matches
- Added a video queue per display: the "+" on a search result or suggestion card queues it, while
  clicking the card still plays it right away
- Added a Loop toggle per display, off by default and locked off while a live stream plays
- Added a Powered switch that turns a display off without losing its place in the video
- Added a per-display audio range (8 to 128 blocks), independent of render distance
- Added Sync Groups for two adjacent displays; each keeps its own audio range, loop state and
  access rules
- Added the server-wide Admin screen (`/display admin`) with per-display power, loop and delete
  controls, a display count, column labels, and an enable/disable-all action

### Improvements

- Every place the mod names itself (menus, window titles, chat, mod lists) now says Nova Display
- Panels, frames, scrollbars, cards and accents use the Nova red palette
- The update check and download links point at the Nova Display repository
- The settings search and the Admin screen no longer rebuild their rows on every frame
- Default Minecraft version is now 26.3 (Java 25 required for that build)

### Fixes

- Intel Macs no longer get the native video decoder (Homebrew dropped that platform); video still
  plays through the bundled FFmpeg player

## Server

### Features

- Added the **Server Staff** access tier, which can moderate any display even when its owner is
  unavailable
- Added the Sync Group, queue, loop, power and audio range commands under `/display`, on the
  Paper/Folia plugin and on the mod's own Fabric, NeoForge and Forge server side
- Added `/display admin` with a mass power toggle that saves all affected displays in one batch
- Display updates now carry the queue and the Sync Group partner, so open menus stay current.
  Adding, removing or skipping queue entries refreshes both linked displays right away

### Improvements

- Chat messages use an "N |" prefix and say Nova Display
- The Paper/Folia plugin no longer sends usage statistics (bStats removed)
- Linked pairs, not single displays, now count toward the Sync Group link limit
- Audio range is validated the same way everywhere (8 to 128 blocks)
- The `/display admin` list is capped, with a message when results are cut off
- Linking and unlinking now explain why they failed (not adjacent, already linked, at the limit)
- Resource pack format is declared per Minecraft version

### Fixes

- New configs list `max_links_per_player` (default 2) and `max_queue_size` (default 25) under
  `[display]`, with comments. Existing configs are left as they are and keep the defaults
- Deleting one display of a Sync Group no longer leaves the other pointing at a missing display
- Fixed a display's queue occasionally being changed from two threads at once
- A corrupted stored link no longer crashes a display on load; it is ignored

## Compatibility

- Servers: Fabric, NeoForge and Forge (mod), Paper and Folia (plugin), Velocity and BungeeCord
  (proxy)
- Existing Dream Displays worlds upgrade in place: the boot test loads a world saved by Dream
  Displays 1.10.12 and keeps its displays
- Mixed versions are safe: older clients ignore the new queue and Sync Group fields, and older
  servers ignore the new menu packets (the client hides those controls there)
- No permission node or config key was renamed. No migration step is needed; a full server restart
  is required to load the new jar

## Known issues

Fixes for these are planned for 1.0.1 and 1.0.2. Workarounds are given where there is one.

- Audio range has no effect while 3D audio is on. Set 3D audio to Off to use it ([#37](https://github.com/ArtelTroyard/nova-display/issues/37))
- **Enable all** on the Admin screen can leave a display that was playing stuck until someone presses
  play on it ([#38](https://github.com/ArtelTroyard/nova-display/issues/38))
- Linked displays don't follow pause or power changes, and a locked display may refuse to sync
  ([#39](https://github.com/ArtelTroyard/nova-display/issues/39)). With more than one Sync Group, the second group can drift apart ([#48](https://github.com/ArtelTroyard/nova-display/issues/48))
- A synced display can start a new video at the previous video's time ([#40](https://github.com/ArtelTroyard/nova-display/issues/40))
- The **Up next** row can spill past the bottom of its panel ([#41](https://github.com/ArtelTroyard/nova-display/issues/41)), and long hover hints can
  run off the screen ([#42](https://github.com/ArtelTroyard/nova-display/issues/42))
- Short or newly uploaded videos can freeze past their end ([#1](https://github.com/ArtelTroyard/nova-display/issues/1)), and YouTube "station"
  streams stutter more than normal live streams ([#2](https://github.com/ArtelTroyard/nova-display/issues/2))
- `/display help` shows the wrong syntax for some commands; the
  [Commands and permissions](https://github.com/ArtelTroyard/nova-display/wiki/Commands-and-Permissions) wiki page is correct
  ([#31](https://github.com/ArtelTroyard/nova-display/issues/31))
- On Fabric, NeoForge and Forge servers, `/display list mine` and `/display list sync` ignore the page
  number ([#30](https://github.com/ArtelTroyard/nova-display/issues/30))
