# Installation

## Which file do I need?

Every release has one jar per loader and Minecraft version, named
`novadisplay-<loader>-<minecraft>-<version>.jar`. Download them from the
[Releases page](https://github.com/ArtelTroyard/nova-display/releases).

| You run | Use |
|---|---|
| A Fabric client or server | `novadisplay-fabric-<mc>-<version>.jar`, plus [Fabric API](https://modrinth.com/mod/fabric-api) |
| A NeoForge client or server (1.21.1 and newer) | `novadisplay-neoforge-<mc>-<version>.jar` |
| A Forge client or server (1.18.2 to 1.20.1) | `novadisplay-forge-<mc>-<version>.jar` |
| A Paper or Folia server | `novadisplay-paper-<version>.jar` (players still need the mod on their client) |
| A Velocity / BungeeCord proxy | `novadisplay-velocity-<version>.jar` / `novadisplay-bungeecord-<version>.jar` (optional, for network-wide broadcasts) |

Supported Minecraft versions: **1.18.2, 1.19.4, 1.20.1, 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3, 26.4**.

Two 1.0.0 server files don't start yet: the Fabric 1.18.2 jar on a dedicated server
([#107](https://github.com/ArtelTroyard/nova-display/issues/107)), and the Paper plugin on Paper older
than 1.21.11 ([#106](https://github.com/ArtelTroyard/nova-display/issues/106)). See
[Troubleshooting](Troubleshooting#fabric-1182-or-an-older-paper-server-wont-start-nova-display) for
what to run instead.

Java: **17** up to 1.20.1, **21** for 1.21.x, **25** for 26.x.

> [!IMPORTANT]
> Players need the mod on their **client** to see and hear displays. The server side decides who
> can do what; the client does the video playback.

### Optional mods
- **Mod Menu** + **Cloth Config** (Fabric): adds a settings screen for the client-side options.
- **LuckPerms**: fine-grained permissions (see [[Commands and Permissions]]).
- **WorldGuard** (Paper): enables the *Region members* access level.

## Upgrading from Dream Displays

Nova Display reads the original mod's data, and adds its new settings with safe defaults. A server boot test
upgrades a world with displays saved by Dream Displays 1.10.12 and checks they survive.

1. **Back up** the display database: `world/dreamdisplays/dreamdisplays.db` on Fabric / NeoForge /
   Forge, or the `plugins/DreamDisplays/` folder on Paper.
2. Replace the Dream Displays jar with the Nova Display jar on the server **and** on every client.
3. Start the server. Existing displays keep their videos; **Loop** and **Powered** come through
   switched **on**, matching Dream Displays, where every display looped.

The config file (`config/dreamdisplays/config.toml`, or `plugins/DreamDisplays/config.toml` on
Paper) needs no changes. The settings Nova Display adds are listed in [[Server Admins]].
