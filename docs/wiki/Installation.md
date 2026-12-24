# Installation

## Which file do I need?

Every release has one jar per loader and Minecraft version, named
`novadisplay-<loader>-<minecraft>-<version>.jar`. Download them from the
[Releases page](https://github.com/ArtelTroyard/nova-display/releases/latest).

| You run | Use |
|---|---|
| A Fabric client or server | `novadisplay-fabric-<mc>-<version>.jar`, plus [Fabric API](https://modrinth.com/mod/fabric-api) |
| A NeoForge client or server (1.21.1 and newer) | `novadisplay-neoforge-<mc>-<version>.jar` |
| A Forge client or server (1.18.2 to 1.20.1) | `novadisplay-forge-<mc>-<version>.jar` |
| A Paper or Folia server | `novadisplay-paper-<version>.jar` (players still need the mod on their client) |
| A Velocity / BungeeCord proxy | `novadisplay-velocity-<version>.jar` / `novadisplay-bungeecord-<version>.jar` (optional, for network-wide broadcasts) |

Supported Minecraft versions: **1.18.2, 1.19.4, 1.20.1, 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3, 26.4**.

Since 1.0.1 the Paper plugin runs on Paper 1.20.1 and newer
([#106](https://github.com/ArtelTroyard/nova-display/issues/106)). A Fabric 1.18.2 dedicated server
needs the full Fabric API jar ([#107](https://github.com/ArtelTroyard/nova-display/issues/107)). See
[Troubleshooting](Troubleshooting#fabric-1182-or-an-older-paper-server-wont-start-nova-display) for
what to run instead.

Java: **17** up to 1.20.1, **21** for 1.21.x, **25** for 26.x.

> [!IMPORTANT]
> Players need the mod on their **client** to see and hear displays. The server side decides who
> can do what; the client does the video playback.

> [!WARNING]
> We can't test every shader pack. If you see flashing with one, turn it off right away and see
> [Troubleshooting](Troubleshooting#shader-packs-flashing-or-wrong-colors).

### Optional mods
- **Mod Menu** + **Cloth Config** (Fabric): adds a settings screen for the client-side options.
- **LuckPerms**: fine-grained permissions (see [[Commands and Permissions]]).
- **[WorldGuard](https://enginehub.org/worldguard)** (Paper only): a separate plugin that protects areas of a world. Nova Display
  doesn't need it. If your server already has it, displays get one more access level,
  [Region members](Using-Displays#region-members-and-worldguard).

## Upgrading from Nova Display 1.0.0

Nova Display 1.0.1 uses its own internal id, `novadisplay`, instead of the original mod's
`dreamdisplays`. Nothing is lost: on first start it moves its folders and keeps your settings.

1. **Back up** the display database: `world/dreamdisplays/dreamdisplays.db` on Fabric / NeoForge /
   Forge, or the `plugins/DreamDisplays/` folder on Paper.
2. Update the server **and** every client together, and remove the old jar first. A 1.0.0 client
   can't use displays on a 1.0.1 server, and the other way around.
3. Fully restart the server (`/reload` isn't enough). Nova Display moves:
   - `config/dreamdisplays/` to `config/novadisplay/` (servers and clients)
   - `world/dreamdisplays/dreamdisplays.db` to `world/novadisplay/novadisplay.db`
   - `plugins/DreamDisplays/` to `plugins/NovaDisplay/` (the Paper plugin is now called `NovaDisplay`)
4. Permission nodes are now `novadisplay.*`. Grants on the old `dreamdisplays.*` nodes still work.
   On Paper, if you granted the wildcard `dreamdisplays.*`, also grant `novadisplay.*`.
   See [[Commands and Permissions]].
5. On Velocity, update the proxy plugin too. Its id is now `novadisplay-proxy`.

## Upgrading from Dream Displays

Nova Display reads the original mod's data, and adds its new settings with safe defaults. A server boot test
upgrades a world with displays saved by Dream Displays 1.10.12 and checks they survive.

1. **Back up** the display database: `world/dreamdisplays/dreamdisplays.db` on Fabric / NeoForge /
   Forge, or the `plugins/DreamDisplays/` folder on Paper.
2. Replace the Dream Displays jar with the Nova Display jar on the server **and** on every client.
3. Start the server. Existing displays keep their videos and move to the Nova Display folders
   listed above; **Loop** and **Powered** come through switched **on**, matching Dream Displays,
   where every display looped.

The config file (`config/novadisplay/config.toml`, or `plugins/NovaDisplay/config.toml` on
Paper) needs no changes. The settings Nova Display adds are listed in [[Server Admins]].
