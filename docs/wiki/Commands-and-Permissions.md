# Commands and permissions

All commands live under `/display`. `this` targets the display you're looking at; `<id>` targets
one by its name (see `/display name`) or id. They work the same on Fabric, NeoForge, Forge, Paper
and Folia.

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

"Fallback" is what applies
when no permissions plugin (e.g. LuckPerms) is installed, or the node is undefined: on Fabric /
NeoForge / Forge "Operator" means op level 2, and on Paper it is whatever the server grants by
default.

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
