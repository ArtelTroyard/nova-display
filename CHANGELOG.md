# Nova Display 1.0.2-beta.4

A test build for 1.0.2, with everything from
[1.0.2-beta.3](https://github.com/ArtelTroyard/nova-display/releases/tag/1.0.2-beta.3). Expect rough edges, back up your
world and server folders first, and report anything that breaks on the
[issue tracker](https://github.com/ArtelTroyard/nova-display/issues). For normal play, use 1.0.1.

Update the server and every client, then restart both (`/reload` isn't enough). There are no database or
permission changes to make. Settings missing from your config files and one new text in the server's `lang` folder are
added by themselves, and everything you changed yourself stays.

**One larger download:** on Windows and Linux, the game downloads a newer FFmpeg build once, in the background. That
is about 290 MB on 64-bit Windows and 115 MB on 64-bit Linux. Macs don't download it.

## Mac players

**Untested and possibly unstable on Macs.** The Mac video decoder passed its automatic tests, so it should
work, but as far as we know nobody has played this beta on a real Mac yet. If you try it, please
[tell us how it goes](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md).

## Other mods and shader packs

We test Nova Display in a clean setup. Other mods can interfere with it in ways we can't control. If you
run into a problem, please send a [bug report](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md)
with your mod list and we'll look into a fix.

There are also too many shader packs, versions and settings for us to test them all. If you see flashing,
turn the shader pack off right away, or run `/display off` to hide all displays for yourself. Rapid flashing
can be unsafe for people with photosensitive epilepsy.

## Client

- FFmpeg files that an older Dream Displays or Nova Display left in the game folder are replaced. They used to stay
  forever, and FFmpeg 9.0 files could fill the log with "Late SEI is not implemented". If the download fails, the old
  files stay in use and the next start tries again
- Windows and Linux now use the FFmpeg 9.1 build of December 31, for the built-in decoder and the separate program
- A yellow chat message names the files that are missing or out of date because they couldn't be updated: FFmpeg,
  yt-dlp, Deno or the mod's own video libraries. It shows once per game start
- If the yt-dlp installed on your computer is more than 90 days old, Nova Display uses its own copy, which it keeps up
  to date. A yt-dlp you chose yourself with `-Ddreamdisplays.ytdlp` is still used. A failed update of our copy no
  longer counts as done
- If the new version of Deno can't be downloaded, an earlier one stays in use. Before, restricted YouTube videos
  couldn't play until the download worked
- A video no longer freezes on its last frame for about a second before it loops or ends, after the display changed
  its quality or you came back to it. If a stream broke off partway, the freeze could last 15 seconds
- Video thumbnails in the display menu no longer turn into the pink and black missing texture. A picture that goes
  missing for another reason is loaded again
- The update notice understands hotfix versions with a fourth number, such as 1.0.2.1
- Settings that a new version brings are added to the end of your existing `config.yml`. Everything in it stays

### Speakers (with Nova Audio)

- **Real 5.1 sound.** On **Advanced**, a video with a 5.1 or 7.1 sound track plays each channel in its own place: left
  and right on the front speakers, the rear channels on the rear speakers, and the center and bass on the screen. The
  side and back channels of 7.1 share the rear speakers. This works with a direct link to a video file. Live streams stay
  stereo, and so far expect stereo from YouTube too, even for videos that were uploaded with 5.1 sound
- With a stereo video, **Advanced** no longer sends a sound that is only on the left or right to the rear speaker of
  that side. The rear speakers only play room sound, such as echo and crowds
- On **Advanced**, the screen is a true center speaker: it plays what left and right share, such as voices, at full
  loudness. Before, it played everything mixed together at half the loudness
- **Off**, **Standard** and **Enhanced** sound the same as before, and so does the game without Nova Audio
- **Standard**, **Enhanced** and **Advanced** are saved for each display, and every display starts on **Standard**. Before,
  one choice counted for all of them, so a new display could start on Enhanced. Choose your level once more for each
  display that has speakers. The setting `audio-level` in `config.yml` isn't used anymore
- The Audio tab says so when a display's Audio range is too short for its speakers, and which range would do

## Server

- Settings that a new version brings are added to your existing `config.toml`, with their comments. Your own values and
  comments stay, and nothing changes in how the server behaves. This happens on a restart and on `/display reload`
- If `config.toml` has a mistake or can't be written, it is left as it is. Staff who may reload see a yellow message
  about it when they join and after `/display reload`, and the console says what is wrong
- The update messages and the version list in `/display stats` understand hotfix versions too

# Nova Display 1.0.2-beta.3

A test build for 1.0.2, with everything from
[1.0.2-beta.2](https://github.com/ArtelTroyard/nova-display/releases/tag/1.0.2-beta.2). Expect rough edges, back up your
world and server folders first, and report anything that breaks on the
[issue tracker](https://github.com/ArtelTroyard/nova-display/issues). For normal play, use 1.0.1.

Update the server and every client, then restart the server (`/reload` isn't enough). There are no
database, `config.toml` or permission changes to make. The messages about the lockout changed and two chat lines
are new: the language files in the server's `lang` folder get them on the restart, and texts you edited yourself
stay as they are. In each player's own `config.yml`, `audio-level` (`standard`, `enhanced` or `advanced`) replaces
`audio-enhanced`, so everyone starts with **Standard** once.

## Mac players

**Untested and possibly unstable on Macs.** The Mac video decoder passed its automatic tests, so it should
work, but as far as we know nobody has played this beta on a real Mac yet. If you try it, please
[tell us how it goes](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md).

## Other mods and shader packs

We test Nova Display in a clean setup. Other mods can interfere with it in ways we can't control. If you
run into a problem, please send a [bug report](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md)
with your mod list and we'll look into a fix.

There are also too many shader packs, versions and settings for us to test them all. If you see flashing,
turn the shader pack off right away, or run `/display off` to hide all displays for yourself. Rapid flashing
can be unsafe for people with photosensitive epilepsy.

## Client

- While the server-wide lockout is on, an aqua **STAFF LOCKOUT** badge with a padlock shows after the title
  on every tab of the display menu and on the Admin screen. Hover over it to see what it means. In a small
  window, the Admin screen only shows the padlock. The server must run this version too, except for the
  Admin screen, where 1.0.2-beta.2 is enough
- While the lockout is on, players who aren't staff see their display controls locked. Hovering over a locked
  control says that the lockout is the reason. Volume, quality and the other settings that only change your
  own view still work
- The Access setting keeps showing the display's own level during the lockout, so staff can still change it
- The Lockout switch on the Admin screen follows a change made by someone else while the screen is open
- Displays play at 1080p at most, for every player. Operators and players with the premium permission could
  pick up to 2160p, which could drop frames or pause on a large display. A saved 1440p or 2160p choice now
  plays at 1080p, and the higher choices are gone from the display menu and the Mod Menu settings
- Tall videos such as YouTube Shorts can play at 1080p. They were limited by their height, so 1080p usually
  gave the 480p version. The Quality slider now shows the same numbers as the video's own quality menu
- A display loads its video once when you join or walk back into range. It used to load twice within about a
  second and drop the first one, which wasted a download and a decoder start
  ([#203](https://github.com/ArtelTroyard/nova-display/issues/203))
- A synced display that is already paused when you join shows the picture it is paused on. It used to show its
  loading bar until someone pressed Play
- A synced display that is a few seconds off is now lined up again, usually within a few minutes. After a
  correction it could stay up to 10 seconds behind or 3.5 seconds ahead for the rest of the video
- Two linked displays that show the same video now share one video player, so their picture and sound can't
  drift apart on your screen, and the video is downloaded and decoded once
  ([#77](https://github.com/ArtelTroyard/nova-display/issues/77)). Both must be on, in Synced or Broadcast
  mode, with the same quality limit and the same proportions. Other pairs keep one player each, as before
- With 3D audio on, linked displays next to each other sound like one wide screen: the left channel comes from
  the left display and the right channel from the right one. In other layouts, such as back to back, the sound
  comes from the nearer display
- When YouTube refuses a video and the display looks it up again, pressing Play (or the server starting it)
  during that lookup counts. It was ignored, and the display gave up after a minute on its loading bar
- Live streams, including 24/7 station channels, are downloaded a few seconds ahead. When the host took about a
  second to start sending each part, the picture froze for more than half a second every few seconds and then
  skipped to catch up
- The scroll bars in the display menu, the Admin list and the Admin details now work with the mouse, like the
  one in the creative inventory. Drag the bar, or click anywhere on it to jump there. Until now they only
  showed the position, and nothing happened when you grabbed them. The bars are also a little wider, and keep
  following while you drag even if the mouse drifts off to the side
- The Admin list scrolls by whole rows, so it no longer stops halfway through one. At the end of the list,
  the last row is always fully in view
- With [Nova Audio](https://github.com/ArtelTroyard/nova-audio) installed, **3D audio** starts on **Standard**,
  where only the display plays. **Enhanced** adds its left and right speakers, and the setting says so when a
  display has them
- New level **Advanced**: Enhanced plus a rear left and a rear right speaker, with the display in the center. The
  rear speakers play the room sound of a video, such as echo, crowds and wide effects. Voices stay in front, and a
  mono video leaves the rear speakers silent. Rear speakers need Nova Audio 1.0.0-beta.2
- The menu has a new **Audio** page with 3D audio, the Audio range and the display's speakers. It shows where each
  speaker is, how to add a missing one and a button to remove it. The **Advanced** page is shorter for it
- The Audio page and the **Coming soon** page list the planned audio features: Nova volume, Full Surround, indoor
  and outdoor sound, and speakers on linked displays
- With 3D audio **Off**, a display is as loud next to one of its speakers as it is next to the screen, and plays
  the same sound. Displays without speakers sound the same as before
- **Enhanced** and **Advanced** can only be chosen on a display that has the speakers for them. On a single display
  without those speakers they are grayed out, and the 3D audio hint says what is missing. The Audio page shows how
  to add them
- Linked displays can't have speakers for now, so they no longer show Nova Audio's badge, levels, tips and
  speaker list. If a pair was linked while it had speakers, `/audio unlink this` still removes them
- Your saved 3D audio level stays the same when you look at a display that can't use it
- With 3D audio on, a display no longer muffles itself when you stand to its side. From about 30 degrees it
  started to count its own blocks as a wall, and from 60 degrees high sounds were over 20 dB too quiet. A display
  set into a wall isn't muffled by the wall around it either
- The same goes for [Nova Audio](https://github.com/ArtelTroyard/nova-audio) speakers that are set into a wall
- With 3D audio on, the echo follows the place the display is in: none outdoors, longer in a large stone hall,
  quieter in a wooden room. It was the same everywhere. Walls and doorways between you and a display still
  muffle it as before
- The Admin details have an **Audio** card with the Audio range. On a server with Nova Audio it also lists the
  display's speakers, where they are and who made them. Both sides need this version
- NeoForge: a very quick sneak + right-click on a display opens its menu too, as on Fabric and Forge
- The menu now shows the same picture as a paused display. It could show an older one, for example when a
  synced display had moved to the server's picture while the menu was closed
- A queued video keeps its title in the Queue tab. After half an hour it could fall back to its link
- The list on the left of the Coming soon tab grows to fit its longest name where the window has room for it
- Clearer punctuation in five hover texts (Loop, Powered, Audio range and Access)
- The log has a line once a minute for each playing synced display, with how far it is from the server. It helps
  when you report displays that drift apart, and holds the display's id but no names or coordinates
- The log says how long looking a video up again took, and what the player was doing when a display gives up

## Server

- [Nova Audio](https://github.com/ArtelTroyard/nova-audio) speakers work on NeoForge, Forge and Paper too, and on
  every Minecraft version Nova Display supports. Until now that was only Fabric 26.3. It needs Nova Audio 1.0.0-beta.2 on
  the server and in the players' games. Without Nova Audio nothing changes. Folia isn't supported by Nova Audio yet
- The server-wide lockout now treats every display as if its access were set to **Server Staff**, for its
  owner too. Before, it only stopped players from placing or changing displays, so they could still pause,
  play and skip videos. Each display's own access isn't changed and counts again when the lockout is turned
  off. Videos keep playing, and the host of a running watch party keeps its controls, as with Server Staff
  access
- The server refuses these actions itself, so older clients can't get around the lockout. They show the
  controls as locked too, and their Access setting says Server Staff until the lockout ends
- `/display play` and `/display pause` follow the lockout too
- The server tells every player whether the lockout is on: when they join, and within about a second when it
  changes. Older clients ignore this
- The `premium` permission no longer unlocks a higher quality, and it did nothing else. You can leave it in
  `config.toml`. A `quality_cap` above 1080 for fullscreen videos has no effect on players with this version
- Displays with Nova Audio speakers can't be linked for now. The chat message says which display has them, with
  a button that removes them (the button needs Nova Audio 1.0.0-beta.2). Pairs that are linked already stay
  linked, and their speakers stay silent
- Singleplayer: displays no longer follow you into the next world you open without restarting the game, and are
  no longer saved into it. Dedicated servers never had this problem. A world that already holds such displays
  drops the ones without blocks when you open it first after starting the game, as before. Remove any others
  with `/display delete`
- Singleplayer: display updates, queues and schedules keep running in the second world you open without
  restarting the game, and a display you delete there stays deleted
- Displays built from slabs and stairs now show for players. The server accepted them but never sent them to
  anyone. Only the server needs this version, and displays you already made show after the update. Black
  concrete has slabs and stairs since Minecraft 26.3

# Nova Display 1.0.2-beta.2

A test build for 1.0.2, with everything from 1.0.2-beta.1 below. Expect rough edges, back up your
world and server folders first, and report anything that breaks on the
[issue tracker](https://github.com/ArtelTroyard/nova-display/issues). For normal play, use 1.0.1.

Update the server and every client, then restart the server (`/reload` isn't enough). There are no
database changes. The server's `config.toml` has one new setting, `beta_updates` under `[display]`. It is
off when missing, so an existing file needs no change. Each player's own `config.yml` gets one new
setting, `audio-enhanced`, on by default.

## Client

- First test with [Nova Audio](https://github.com/ArtelTroyard/nova-audio), the speaker add-on that is
  still in development. With it installed, **3D audio** offers Off, **Standard** (the 3D audio you know)
  and **Enhanced**, which also plays a display's left and right speakers. Without it, nothing changes and
  no extra choice shows. Fabric 26.3 only, on the server and the client; linked displays keep their normal
  sound for now
- While Nova Audio is installed, the 3D audio setting has a green **NOVA AUDIO** badge with a speaker
- The list of settings on the left of a tab only shows when the page has to scroll. The Advanced tab fits
  on one page, so its settings now use the full width. Coming soon keeps its list
- The Queue tab shows each video's title above its link. A link without a known title shows on its
  own, as before ([#46](https://github.com/ArtelTroyard/nova-display/issues/46))
- The Admin details also show titles for Twitch, Vimeo, Kick and Bilibili videos
- Powered on the Advanced tab is marked "Owner only". Other players were told that a watch party or
  broadcast locked it, even when there was none
- With a shader pack on, a playing display no longer makes the ground and sky flash or turn white. Seen
  with Photon at night, in 1.0.1 and 1.0.2-beta.1
- Displays load on 1.18.2 when a launcher joins the server directly (the `--server` option). Joining
  from the server list already worked
- Paste a YouTube playlist link into the search box to play it, or to queue it with the **+**
  ([#52](https://github.com/ArtelTroyard/nova-display/issues/52)). The server must run this version too
- The Queue tab has a **Clear queue** button next to Skip. Both also show in the menu of a display whose
  video failed to load, so a video that can't play no longer holds up the queue
- The first video no longer depends on one FFmpeg download that is sometimes offline. On Windows and Linux,
  the mod now gets a fixed FFmpeg 9.1 build and checks its checksum, and uses the old address as the backup
- The Admin screen has a **Lockout** switch at the top right, if the server runs this version too
  ([#138](https://github.com/ArtelTroyard/nova-display/issues/138))

## Server

- Public YouTube playlists: `/display video this <playlist link>` plays one, and
  `/display queue this add <playlist link>` adds one to the end of the queue. A playlist adds its first 20
  videos, or fewer if `max_queue_size` leaves less room. Live streams are left out, because they never end
- While playlist videos wait in a queue, nobody can switch the display to another video. Clear the queue
  first. You can still skip, remove videos and add more to the end
- A link to one video that was opened from a playlist (`watch?v=...&list=...`) still means that one video
- Going back to an older version empties queues that hold playlist videos
- New server-wide lockout: while it is on, only staff can place, change or delete displays. Videos and
  queues keep running, and players can still play, pause and seek
  ([#12](https://github.com/ArtelTroyard/nova-display/issues/12))
- `/display admin lockout on` and `/display admin lockout off` set it, also from the console;
  `/display admin lockout` shows it. It needs the same permission as the Admin screen
  (`delete_others`, operators by default)
- The lockout is off by default, works at once without a reload, and stays on after a restart. The
  server keeps it in `config/novadisplay/change-lockout.json`, on every platform
- `/display admin` opens even when the server has no displays, so staff can reach the switch
- The message that the Admin list was cut short shows its two numbers again
- `/display play` and `/display pause` work without a target: they use the display you look at
- The download links in chat open the newest full release instead of the list of all releases, where a
  beta can be at the top. They are red now, like the update messages. Messages you edited keep their
  color. The update arrow in the menu opens the newest full release too
- New setting `beta_updates` under `[display]` in `config.toml`, off by default. Turn it on if your
  server runs a beta or alpha build: update messages and download links then include those builds.
  Links follow `/display reload`; update messages follow within an hour or after a restart
- A scheduled pause on two linked displays pauses both. In 1.0.2-beta.1, one of them could start
  playing again right away

# Nova Display 1.0.2-beta.1

A test build for 1.0.2, made in December 2026. Expect rough edges, back up your world and server
folders first, and report anything that breaks on the
[issue tracker](https://github.com/ArtelTroyard/nova-display/issues). For normal play, use 1.0.1.

Update the server and every client, then restart the server (`/reload` isn't enough). There are no
config or database changes.

## Client

- The pop-out's close and resize buttons sit on a dark box with a light outline, so they show on any
  video ([#175](https://github.com/ArtelTroyard/nova-display/issues/175))
- **Report** says that it goes to the server's staff on Discord, and asks before sending
  ([#194](https://github.com/ArtelTroyard/nova-display/issues/194))
- The Queue tab shows the right commands: `/display queue this add <url>` and
  `/display queue this list` ([#190](https://github.com/ArtelTroyard/nova-display/issues/190))
- A display you see for the first time should no longer stay on its loading bar
  ([#192](https://github.com/ArtelTroyard/nova-display/issues/192))
- Pausing a synced display moves it to the server's exact position and shows that picture, so linked
  displays pause on the same one ([#180](https://github.com/ArtelTroyard/nova-display/issues/180))
- The menu preview and the pop-out settle on the same picture as the paused display ([#181](https://github.com/ArtelTroyard/nova-display/issues/181))
- Moving through a paused video shows the new picture right away
- One YouTube cut-off uses one recovery try instead of up to four ([#183](https://github.com/ArtelTroyard/nova-display/issues/183))
- Dragging the scrollbar in the video picker no longer makes the list jump, and the list ends with
  "No more results" ([#50](https://github.com/ArtelTroyard/nova-display/issues/50))
- Hover hints are easier to find: they show along a setting's whole line, not only on its name, and the
  icon buttons say what they do ([#137](https://github.com/ArtelTroyard/nova-display/issues/137))
- Hovering a search result shows its full title when the card cuts it off
  ([#142](https://github.com/ArtelTroyard/nova-display/issues/142))
- Long hover hints wrap instead of running off the screen ([#42](https://github.com/ArtelTroyard/nova-display/issues/42))
- On the Admin screen, click a display to see its details: size, access, audio range, Sync Group, the
  video and its position, and the whole queue. The server must run 1.0.2 too
  ([#102](https://github.com/ArtelTroyard/nova-display/issues/102))
- The Admin list names a display without a name by its place, and keeps its scroll position after you
  change something ([#43](https://github.com/ArtelTroyard/nova-display/issues/43))
- Click the number beside the Audio range slider to type an exact distance
  ([#163](https://github.com/ArtelTroyard/nova-display/issues/163))
- With 3D audio on, a display straight behind you sounds centered instead of jumping to one ear, and
  the sound fades out over the outer half of the audio range instead of the last quarter
  ([#163](https://github.com/ArtelTroyard/nova-display/issues/163))

## Server

- `/display video`, `loop` and `audiorange` change the linked display too, if you may change that one.
  The menu now checks this for videos as well ([#179](https://github.com/ArtelTroyard/nova-display/issues/179))
- New commands `/display play this|<id>` and `/display pause this|<id>`, the same as the menu's button.
  They need `novadisplay.video`, which every player has by default
- `/display play`, `pause` and `schedule` act on both displays of a Sync Group, like the other playback
  commands already do
- Players can link two displays they own without the `novadisplay.remote` permission. The distance
  rule and the Sync Group limit still apply ([#189](https://github.com/ArtelTroyard/nova-display/issues/189))
- The message for a refused link says how close the displays must be
- The menu's buttons follow a change of staff rights within about a second, without rejoining, and a
  refused playback press puts your picture back in step right away ([#197](https://github.com/ArtelTroyard/nova-display/issues/197))
- Changing a queue checks your rights on the linked display too, because both share one queue
- `/display queue this add` says so when Loop is on and the queue won't play ([#143](https://github.com/ArtelTroyard/nova-display/issues/143))
- If the old `dreamdisplays.db` can't be renamed, the server keeps using it and tries again on the next
  start, instead of starting with an empty database ([#184](https://github.com/ArtelTroyard/nova-display/issues/184))
- On Paper, a grant of the old wildcard `dreamdisplays.*` should now cover the new permissions
  ([#185](https://github.com/ArtelTroyard/nova-display/issues/185))

# Nova Display 1.0.1

Released December 23, 2026, and **replaced on December 24, 2026 with a hotfix for a major bug**. The
version number stayed the same.

## Hotfix, December 24, 2026

**If you downloaded 1.0.1 before this hotfix and play with a shader pack, please download it again.** In the
first 1.0.1 files, a playing display could make the whole screen flash rapidly while a shader pack was on.
Rapid flashing can be unsafe for people with photosensitive epilepsy.

- **Rapid flashing with shader packs is fixed.** The ground could flash and the night sky could turn white
  while a display played. We found this with the Photon shader pack (v1.4) on Fabric 26.3. The cause was in
  Nova Display's own code, not in Photon. In a live test with this fix, Photon no longer flashed, by day or
  at night
- **The first video no longer depends on one FFmpeg download.** Nova Display downloads FFmpeg before it plays
  its first video, and on Windows and Linux that download was sometimes offline. The mod now gets a fixed
  FFmpeg 9.1 build, checks that the file is intact, and keeps the old address as a backup

**Other shader packs:** we don't know whether others had the same problem. The fix isn't specific to Photon,
but we can't test every pack. If anything still flashes, turn the shader pack off right away, or run
`/display off` to hide all displays for yourself. Then please
[report it](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md) with the shader
pack's name and version. Don't bring the flashing back just to record it.

**Do you have the fixed file?** The old and new files have the same name and version, and the game can't tell
you which one you have. If you aren't sure, download it again from this release. To check a file, compare its
SHA-256 with `SHA256SUMS.txt` on this release. On Windows, `certutil -hashfile <file> SHA256` shows it. Files
from before the hotfix don't match.

**Updating:** players replace the old 1.0.1 file and restart the game. Both fixes are in the client, so
updating a server is optional, and old and new 1.0.1 files work together. There are no config, permission or
database changes. The test build 1.0.2-beta.1 still has the flashing bug.

**CurseForge:** the hotfix is pending release there. The 1.0.1 files waiting for review on CurseForge don't
have it yet.

## About 1.0.1

This is the release where Nova Display becomes its own mod: its own
internal id, a new display menu and logo, and fixes for the problems found in 1.0.0. Back up your
world and server folders before updating, and report anything that breaks on the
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
  On Paper, if you granted the wildcard `dreamdisplays.*`, also grant `novadisplay.*`
  ([#185](https://github.com/ArtelTroyard/nova-display/issues/185)). Move your other LuckPerms grants
  to `novadisplay.*` when convenient; the old names will be dropped in a later release.
- The Velocity proxy plugin id is now `novadisplay-proxy`; update the proxy together with the
  servers.
- Access: 1.0.0 treated displays set to **Everyone** as **Server Staff**. Everyone is back in
  1.0.1 ([#140](https://github.com/ArtelTroyard/nova-display/issues/140)), and displays that still
  have their old setting return to it by themselves. A display that was changed while it showed
  Server Staff keeps Server Staff, and its owner can't switch it back: server staff can set it to
  Everyone again on the display menu's **Access & sync** tab.

If you ran a 1.0.1 alpha build (December 14 to 22), replace it on the server and every client too,
then restart the server. There are no further config or database changes.

## Client

### Improvements

- Redesigned display menu with tabs: **Playback** (player, video search, Quality and Loop),
  **Queue** (Up next list with Skip and remove), **Access & sync**, **Advanced**, **Owner** and
  **Coming soon** (features planned for later releases). The search box sits at the end of the tab
  row, and a credits footer links the original Dream Displays. The **Moderation** tab is now called
  **Owner** ([#122](https://github.com/ArtelTroyard/nova-display/issues/122),
  [#125](https://github.com/ArtelTroyard/nova-display/issues/125),
  [#128](https://github.com/ArtelTroyard/nova-display/issues/128),
  [#131](https://github.com/ArtelTroyard/nova-display/issues/131))
- **Quality** and **Loop** sit at the top of the **Playback** tab, next to the Preview title
  ([#141](https://github.com/ArtelTroyard/nova-display/issues/141))
- The **Owner** tab has an **Unlink display** button while a display is linked
- Deleting a display now asks first, in the display menu and on the Admin screen. Deleting a linked
  display removes only that one and unlinks the other
- The Admin screen shows each display's name, whether it's linked and with which display. The old
  "SYNCED" label only meant the playback mode, so it now reads "Playback: Synced"
- **3D audio** is now simply **Off** or **On**. Enhanced and Advanced did exactly the same thing; an
  Advanced level will return once it sounds different
  ([#169](https://github.com/ArtelTroyard/nova-display/issues/169))
- The volume slider shows the volume as a number while you hover or drag it
  ([#150](https://github.com/ArtelTroyard/nova-display/issues/150))
- A display whose video fails to load now says **Failed to load** on the screen, with the reason
  and how to try again, instead of showing only a yellow bar on a blank screen. Its menu keeps the
  video search, so you can pick another video right there
- A display that loads for a full minute without showing a picture now stops and counts as
  **Failed to load** (Timed out), instead of showing the loading bar forever. Paused time and the
  first download of the video tools don't count
- A private, removed, age-restricted, members-only or region-blocked YouTube video now says why it
  can't play instead of showing a general error
  ([#148](https://github.com/ArtelTroyard/nova-display/issues/148))
- The menus and server messages are now fully translated in all 11 other languages: Belarusian,
  Chinese (Simplified), Czech, French, German, Hebrew, Italian, Polish, Russian, Spanish and
  Ukrainian. Native speakers haven't checked them yet, so please report anything that reads wrong
- Chinese menu text now wraps onto the next line instead of being cut off
- The mod icon is now the official Nova Display logo
  ([#82](https://github.com/ArtelTroyard/nova-display/issues/82))
- Smaller icons on the menu's buttons ([#130](https://github.com/ArtelTroyard/nova-display/issues/130))
- The "new version available" chat message only announces full releases, like the arrow in the menu,
  and reminders that Nova Display needs an update are now red

### Fixes

- YouTube videos no longer stall, or stop and start over about every minute. YouTube cuts some
  streams off after roughly 60 seconds; Nova Display checks for that before playing, asks for the
  video another way, and continues from where it stopped if a stream is still cut off
  ([#147](https://github.com/ArtelTroyard/nova-display/issues/147))
- A video that gets stuck on its last frame (seen with short, newly uploaded videos) now ends, and
  loops or stops as set, instead of freezing for half a minute. A video that stops mid-play restarts
  after 15 seconds instead of 45 ([#1](https://github.com/ArtelTroyard/nova-display/issues/1))
- A synced display playing a long video no longer freezes and keeps reopening the stream, and a
  short looping video no longer reloads during every loop
  ([#139](https://github.com/ArtelTroyard/nova-display/issues/139))
- Linked displays that loop the same short video no longer cut each other off, and get back in step
  each time the video starts over
- A synced display starts a new video from the beginning, also when the same link is pasted
  again, instead of at the previous video's time
  ([#40](https://github.com/ArtelTroyard/nova-display/issues/40))
- Picture-in-picture only opens when you open it. It could reopen by itself when you joined a server
  or flew past a display that had it open earlier. If you leave a server with it open, open it again
  from the display menu after you rejoin
- The Audio range setting now works while 3D audio is on: sound fades out near the edge of the
  range and stops beyond it
  ([#37](https://github.com/ArtelTroyard/nova-display/issues/37))
- Windows: updating Nova Display no longer turns off its faster video decoder. The new version
  couldn't replace the decoder file of the one before it, so videos fell back to a slower way of
  playing
- Linux, Minecraft 1.21.1: the first download of the video tools could fail with "Integrity check
  (CRC64) does not match" because two of them were unpacked at the same time. Videos then used a
  slower way of playing
- Intel Macs get the native video decoder again, built from FFmpeg in CI now that Homebrew no
  longer ships Intel Mac builds ([#5](https://github.com/ArtelTroyard/nova-display/issues/5))
- The **Up next** list has its own **Queue** tab, so it no longer spills past the bottom of the
  menu ([#41](https://github.com/ArtelTroyard/nova-display/issues/41))
- The Admin screen's switches show as switches again instead of blank white boxes, and its Delete
  buttons no longer cover the scrollbar
  ([#123](https://github.com/ArtelTroyard/nova-display/issues/123))
- Displays that start playing at the same moment no longer cause an error while saving the list of
  watched videos

## Server

### Improvements

- Linking two displays sets both to **Synced**, and the pair shares its playback mode, Loop, Audio
  range and the Admin screen's Powered and Loop switches. Volume, mute, quality and brightness
  changed on one also change on the other, but stay your own settings: other players keep theirs
  ([#149](https://github.com/ArtelTroyard/nova-display/issues/149))
- The server's message files in the `lang` folder next to `config.toml` now update by themselves when
  the server starts or on `/display reload`. Messages you changed yourself are kept, and you no longer
  need to delete the folder. A new `.shipped.json` file in it keeps track of which messages are yours.
  If a file can't be updated, players who may use `/display reload` see a yellow message that says how
  to fix it
- Paper: a display with no players nearby no longer costs the server anything. Its details used to be
  put together once a second, WorldGuard check included, even with nobody there to receive them

### Fixes

- The Paper plugin loads on Paper 1.20.1 and newer. 1.0.0 needed 1.21.11
  ([#106](https://github.com/ArtelTroyard/nova-display/issues/106))
- Linked displays (Sync Groups) now follow pause, play, seek and power on/off, not only new
  videos, and owners and Server Staff can link displays in Broadcast mode
  ([#39](https://github.com/ArtelTroyard/nova-display/issues/39))
- Newly linked displays start in step, and stay together after a pause or seek, instead of keeping
  an offset until the next video ([#48](https://github.com/ArtelTroyard/nova-display/issues/48))
- The **Everyone** access level is back
  ([#140](https://github.com/ArtelTroyard/nova-display/issues/140))
- Owners and Server Staff can change a Broadcast display's Access setting
  ([#126](https://github.com/ArtelTroyard/nova-display/issues/126))
- A display's queue moves on to the next video in Local mode too. Broadcast displays always loop,
  so their queue only moves with **Skip** ([#124](https://github.com/ArtelTroyard/nova-display/issues/124))
- A powered-off display stays off, without audio, after its video changes or it comes back into
  view ([#127](https://github.com/ArtelTroyard/nova-display/issues/127))
- The Admin screen shows each display's owner by name. An owner the server hasn't seen since
  updating shows as unknown until they join again
  ([#101](https://github.com/ArtelTroyard/nova-display/issues/101))
- `/display list mine` and `/display list sync` show the requested page on Fabric, NeoForge and
  Forge ([#30](https://github.com/ArtelTroyard/nova-display/issues/30))
- `/display help` shows the correct syntax for `video`, `info`, `delete`, `list`, `schedule` and
  `fullscreen start` in every language ([#31](https://github.com/ArtelTroyard/nova-display/issues/31))

## Known issues

Fixes for these are planned for 1.0.2.

- If another program has the old database open during the first start after updating, the server can
  start with an empty one, and your displays seem to be missing. The old file isn't lost;
  [#184](https://github.com/ArtelTroyard/nova-display/issues/184) explains how to get them back
- A display you see for the first time can sometimes stay on its loading bar. Pressing Play in its
  menu should start the video
  ([#192](https://github.com/ArtelTroyard/nova-display/issues/192))
- `/display video`, `loop` and `audiorange` change only the display you name, not the one it's linked
  with. Use the display menu to change both
  ([#179](https://github.com/ArtelTroyard/nova-display/issues/179))
- Players without operator rights can't link their own displays, because naming the second display
  needs the `novadisplay.remote` permission. Ask a staff member to link them
  ([#189](https://github.com/ArtelTroyard/nova-display/issues/189))
- The Queue tab's hint shows `/display queue add <url>`, which doesn't work. Use
  `/display queue this add <url>` ([#190](https://github.com/ArtelTroyard/nova-display/issues/190))
- Two linked displays can be up to about a second apart, which shows when they're paused
  ([#180](https://github.com/ArtelTroyard/nova-display/issues/180)), and a paused display's menu
  preview can show a slightly later picture than the display
  ([#181](https://github.com/ArtelTroyard/nova-display/issues/181))
- The picture-in-picture close and resize buttons are hard to see on a white or black video
  ([#175](https://github.com/ArtelTroyard/nova-display/issues/175))
- Hovering a setting may not show its explanation
  ([#137](https://github.com/ArtelTroyard/nova-display/issues/137))
- **Enable all** on the Admin screen can leave a display that was playing stuck until someone presses
  play on it ([#38](https://github.com/ArtelTroyard/nova-display/issues/38))
- A short black screen can show at the end of a looping video before it restarts
  ([#100](https://github.com/ArtelTroyard/nova-display/issues/100))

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
