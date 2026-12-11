# Server admins

## The Admin screen *(new)*

`/display admin` opens a list of **every display on the server**, wherever you are standing.

<img alt="UI render of the Nova Display Admin screen (a mockup, not an in-game screenshot)" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/admin-render.png" width="760">

*UI render of the Admin screen: a design mockup, not an in-game screenshot. Owners, coordinates and links are examples, and in game the screen uses Minecraft's own panel and button art.*

Each row shows the owner, world and coordinates, playback mode, whether it is in a Sync Group, and
its link. Per row you can switch **power** and **loop**, or **delete** the display. **Enable all** /
**Disable all** power every display on or off at once, for example before an announcement or
while a build area is closed.

The list shows up to 500 displays; if there are more, it says so, and `/display list` can filter
by owner, world or Sync Group.

Only players with `dreamdisplays.delete.others` (operators by default) can open it. The server
re-checks that permission on every action, so a modified client can't get around it.

## Access levels and staff

"Staff" in Nova Display means anyone with `dreamdisplays.delete.others`. Staff can always
manage any display, and they alone can set or clear the **Server Staff** access level, which locks
the display's own owner out. That makes it useful for event screens, RP props or a display that
needs moderating while its owner is offline.

## Configuration

The config lives at `config/dreamdisplays/config.toml` (Fabric / NeoForge / Forge) or
`plugins/DreamDisplays/config.toml` (Paper / Folia). Run `/display reload` after editing it.

Nova Display adds two settings under `[display]`. A newly generated config.toml already lists them;
a config created by an older build won't, so add them yourself:

```toml
[display]
# Max Sync Groups one player may hold at once. A linked pair counts as one group
# Staff with the delete_others permission are never capped. 0 or less disables linking for everyone else
max_links_per_player = 2

# Max videos a display's queue can hold. Adding past this is refused, nothing is dropped
max_queue_size = 25
```

Left out, they default to the values above.

Everything else in the file (selection tool, base block, size limits, permissions, custom media
hosts, fullscreen broadcasts, storage) works as in Dream Displays; the original wiki's
[Server admins](https://github.com/arnodoelinger/dreamdisplays/wiki/%C2%A74.-Server-admins) page
describes those sections.

## Paper and Folia

The Paper plugin jar runs on both. Nova Display has been boot-tested on **Paper 26.3** and **Folia 26.3**:
the plugin loads, enables, answers `/display` and shuts down cleanly. Selection particles are not
shown on Folia (a limitation carried over from Dream Displays).

The plugin does not collect or send usage statistics.
