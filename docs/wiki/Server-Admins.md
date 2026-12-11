# Server admins

## The Admin screen *(new)*

`/display admin` opens a list of **every display on the server**, wherever you are standing.

<img alt="The Nova Display Admin screen (composed from the mod's UI sprites)" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/admin.png" width="760">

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

Settings Nova Display adds are **not** in the generated file yet. Add them under `[display]` to change
them:

```toml
[display]
# Sync Groups a non-staff player may hold at once (a linked pair counts as one). 0 disables linking.
max_links_per_player = 2
# Videos a display's queue can hold.
max_queue_size = 25
```

Everything else in the file (selection tool, base block, size limits, permissions, custom media
hosts, fullscreen broadcasts, storage) works as in 1.x; the original wiki's
[Server admins](https://github.com/arnodoelinger/dreamdisplays/wiki/%C2%A74.-Server-admins) page
describes those sections.

## Paper and Folia

The Paper plugin jar runs on both. Nova Display has been boot-tested on **Paper 26.3** and **Folia 26.3**:
the plugin loads, enables, answers `/display` and shuts down cleanly. Selection particles are not
shown on Folia (a 1.x limitation).

On Paper, the plugin reports anonymous usage statistics through bStats, to the original project's
dashboard.
