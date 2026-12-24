# Commands and permissions

Every command starts with `/display` and works the same on Fabric, NeoForge, Forge, Paper and Folia. How to read them:

- `<display>` is `this` (the display you're looking at) or a display's name or id. A name or id needs the `novadisplay.remote` permission (operators by default).
- `<...>` is required, `[...]` is optional, and `a|b` means type one of them.
- `[lang]` is an optional two-letter audio language, such as `en` or `de`.

## Build and manage

- `/display create`: Turns your selection into a display. Select first with the diamond axe: left-click one corner, right-click the other.
- `/display video <display> <url> [lang]`: Sets what a display plays.
- `/display name <display> [name]`: Gives a display a short name to use instead of its id (letters, numbers, `_` and `-`, up to 32). Leave out the name to see the current one.
- `/display info <display>`: Shows a display's details.
- `/display delete <display>`: Deletes a display.
- `/display list [page]`: Lists every display, 10 per page.
- `/display list mine|sync [page]`: Lists only your displays, or only synced ones.
- `/display list world|owner <name> [page]`: Lists only the displays in one world, or owned by one player.

## Playback

- `/display loop <display> [on|off]`: Replays the video from the start when it ends.
- `/display power <display> [on|off]`: Turns a display on or off.
- `/display audiorange <display> [blocks|auto]`: How far the sound carries, 8 to 128 blocks. `auto` uses each player's own setting.
- `/display schedule <display> play|pause <time>`: Plays or pauses at a time of day. Time is `HH:mm` or `HH:mm:ss` on a 24-hour clock, in your own time zone.
- `/display schedule <display> cancel`: Cancels the scheduled play or pause.

Leave out the last part of `loop`, `power`, `audiorange` or `schedule` to see the current setting.

## Queue

- `/display queue <display> add <url> [lang]`: Adds a video to play after the current one.
- `/display queue <display> list`: Shows the queue, numbered from 1.
- `/display queue <display> remove <number>`: Removes one video, by its number in the list.
- `/display queue <display> skip`: Skips to the next video.
- `/display queue <display> clear`: Empties the queue.

## Sync Groups

- `/display link <display> <other>`: Links two displays so they play in sync. They must touch or have one block between them, for staff too. `<other>` is the second display's name or id.
- `/display unlink <display>`: Takes a display out of its Sync Group.

## Showing or hiding displays

- `/display off [player]`: Hides all displays for you, or for the named player.
- `/display on [player]`: Shows them again.

## Fullscreen broadcasts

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

## Staff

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
