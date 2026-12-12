# Roadmap

Target: **Sunday, December 20, 2026**. Follow progress on the
[Roadmap: Dec 20 milestone](https://github.com/ArtelTroyard/nova-display/milestone/1), or see
every task with its status and priority on the **[project board](https://github.com/users/ArtelTroyard/projects/3)**.
The fixes are the priority for that date. The new features are best effort and will come in a
later feature release. 1.0.0 passed its
[live server test](https://github.com/ArtelTroyard/nova-display/issues/32) on December 11, 2026,
and the fixes below come from that test and earlier reports.

**In the live build** (1.0.0, as of December 11, 2026)

| Change | What it did |
|---|---|
| [#3](https://github.com/ArtelTroyard/nova-display/issues/3), [#7](https://github.com/ArtelTroyard/nova-display/pull/7) | Added the Nova Display settings, including the queue limits, to the generated `config.toml` |
| [#6](https://github.com/ArtelTroyard/nova-display/pull/6) | Removed bStats usage statistics from the Paper / Folia plugin |
| [#9](https://github.com/ArtelTroyard/nova-display/pull/9) | Added the AI disclosure to the README |
| [#16](https://github.com/ArtelTroyard/nova-display/issues/16) | The tabbed display menu: Playback, Access & sync, Advanced and Moderation tabs, the queue list with Skip, and Remove sync |

**Fixes for the next releases**

| Issue | What it fixes |
|---|---|
| [#1](https://github.com/ArtelTroyard/nova-display/issues/1) | Short or newly uploaded videos can freeze past their end |
| [#2](https://github.com/ArtelTroyard/nova-display/issues/2) | YouTube "station" streams stutter more than normal live streams |
| [#5](https://github.com/ArtelTroyard/nova-display/issues/5) | Restore the native video decoder for Intel Macs (fixed, ships with the next release) |
| [#30](https://github.com/ArtelTroyard/nova-display/issues/30) | `/display list mine` and `list sync` ignore the page number on Fabric, NeoForge and Forge |
| [#31](https://github.com/ArtelTroyard/nova-display/issues/31) | The in-game `/display help` shows the wrong command syntax |
| [#37](https://github.com/ArtelTroyard/nova-display/issues/37) | Audio range has no effect while 3D audio is on |
| [#38](https://github.com/ArtelTroyard/nova-display/issues/38) | Enable all on the Admin screen doesn't restart displays that were playing |
| [#39](https://github.com/ArtelTroyard/nova-display/issues/39) | Linked displays don't follow pause or power, and locked displays refuse a sync |
| [#40](https://github.com/ArtelTroyard/nova-display/issues/40) | A synced display starts a new video at the previous video's time |
| [#48](https://github.com/ArtelTroyard/nova-display/issues/48) | A second Sync Group sometimes doesn't stay in sync |
| [#41](https://github.com/ArtelTroyard/nova-display/issues/41) | The Up next row overflows the display settings panel |
| [#42](https://github.com/ArtelTroyard/nova-display/issues/42) | Long hover hints run off the screen |
| [#50](https://github.com/ArtelTroyard/nova-display/issues/50) | The video picker's scrollbar jumps while dragging |
| [#36](https://github.com/ArtelTroyard/nova-display/issues/36) | Move the internal `dreamdisplays` folders and permission names to Nova's own, with an automatic migration |

**New features**

| Issue | What it adds |
|---|---|
| [#10](https://github.com/ArtelTroyard/nova-display/issues/10) | UI color presets, so you can pick a panel color instead of the fixed Nova red |
| [#11](https://github.com/ArtelTroyard/nova-display/issues/11) | Open the Admin screen from Mod Menu (operators only) |
| [#12](https://github.com/ArtelTroyard/nova-display/issues/12) | Server-wide lockout: one switch that stops non-staff players from placing or changing displays |
| [#13](https://github.com/ArtelTroyard/nova-display/issues/13) | Optional speakers, placed by command, that play a display's audio from another spot (normal audio stays the default) |
| [#43](https://github.com/ArtelTroyard/nova-display/issues/43) | An easier-to-read Admin screen: display names first, clearer on/off controls |
| [#44](https://github.com/ArtelTroyard/nova-display/issues/44) | Powering a display off resets its player instead of only pausing it |
| [#45](https://github.com/ArtelTroyard/nova-display/issues/45) | Owners can whitelist players on a Locked display |
| [#46](https://github.com/ArtelTroyard/nova-display/issues/46) | Video titles in the queue list |
| [#47](https://github.com/ArtelTroyard/nova-display/issues/47) | A refreshed loading bar, error screen and menu header |

Have an idea or found a bug? See [[Reporting Bugs]].
