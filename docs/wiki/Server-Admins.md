# Server admins

## The Admin screen

`/display admin` opens a list of **every display on the server**, wherever you are standing.

<img alt="UI render of the Nova Display Admin screen (a mockup, not an in-game screenshot)" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/admin-render.png" width="760">

*UI render of the Admin screen: a design mockup, not an in-game screenshot. Owners, coordinates and links are examples.*

Each row shows the display's name, its owner, the display it's linked with, its world and
coordinates, its playback mode and its video link. Per row you can switch **power** and **loop**, or **delete** the display. **Enable all** /
**Disable all** power every display on or off at once, for example before an announcement or
while a build area is closed.

The list shows up to 500 displays; if there are more, it says so, and `/display list` can filter
by owner, world or Sync Group.

Only players with `novadisplay.delete.others` (operators by default) can open it. The server
re-checks that permission on every action, so a modified client can't get around it.

## Access levels and staff

"Staff" in Nova Display means anyone with `novadisplay.delete.others`. Staff can always
manage any display, and they alone can set or clear the **Server Staff** access level, which locks
the display's own owner out. That makes it useful for event screens, RP props or a display that
needs moderating while its owner is offline.

### Region members

On Paper servers with the separate [WorldGuard](https://enginehub.org/worldguard) plugin, displays also
get a **Region members** level: owners and members of the WorldGuard region a display stands in can
control it. New displays made inside a region start on it. Nova Display works without WorldGuard and
never changes its regions.

If you remove WorldGuard later, displays left on **Region members** can only be controlled by their
owner and staff until someone picks another level.

## Player reports

Reporting is **off by default**, and the **Report** button stays hidden until you turn it on. Reports
go only to a Discord channel you choose. There is no report list in the game, and nothing is sent to
Nova Display's developer.

1. In Discord, create a webhook for the channel that should receive reports.
2. Paste its URL into `config.toml`:

   ```toml
   [reports]
   webhook_url = "your Discord webhook URL"
   cooldown = 30
   ```

3. Run `/display reload`. Players who are already online see the button after they rejoin.

Each report contains the display's location, video link and id, and the names of its owner and of the
player who reported it. `cooldown` is the wait between reports, in seconds. Keep the webhook URL private:
anyone who has it can post in that channel. To turn reporting off, set `webhook_url = ""`.

## Configuration

The config lives at `config/novadisplay/config.toml` (Fabric / NeoForge / Forge) or
`plugins/NovaDisplay/config.toml` (Paper / Folia). Run `/display reload` after editing it.

Nova Display adds three settings under `[display]`. A newly generated config.toml already lists them;
a config created by an older build won't, so add them yourself:

```toml
[display]
# Max Sync Groups one player may hold at once. A linked pair counts as one group
# Staff with the delete_others permission are never capped. 0 or less disables linking for everyone else
max_links_per_player = 2

# Max videos a display's queue can hold. Adding past this is refused, nothing is dropped
max_queue_size = 25

# Whether update messages and download links include beta and alpha builds
# false: only full releases. true: the newest build of any kind
beta_updates = false
```

Left out, they default to the values above.

`beta_updates` needs 1.0.2-beta.2 or newer. Turn it on if your server runs a beta or alpha build. The download links in chat then open
the list of all releases, with the newest at the top, instead of the newest full release. The links
follow `/display reload` at once; update messages follow at the next hourly check or after a restart.

There is no setting for how far apart linked displays may be. They must touch or have one block
between them, in the same world, and that applies to staff too.

### Server messages

The `lang` folder next to `config.toml` holds the server's messages, one file per language. To
change a message, edit it there and run `/display reload`. When Nova Display is updated, it updates
the messages you haven't changed and keeps yours, so you never need to delete the folder. Leave the
`.shipped.json` file in it alone; Nova Display uses it to tell which messages are yours.

If a file can't be updated, players who may use `/display reload` see a yellow reminder in chat when
they join. Check that the server may write to the `lang` folder, then run `/display reload`.

Everything else in the file (selection tool, base block, size limits, permissions, custom media
hosts, fullscreen broadcasts, storage) is explained by the comments in the file itself. If
something is unclear, ask in [Discussions](https://github.com/ArtelTroyard/nova-display/discussions).

## Paper and Folia

The Paper plugin jar runs on both. Nova Display has been boot-tested on **Paper 26.3** and **Folia 26.3**:
the plugin loads, enables, answers `/display` and shuts down cleanly. Selection particles are not
shown on Folia (a limitation carried over from Dream Displays).

The plugin does not collect or send usage statistics.
