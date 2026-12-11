# Roadmap

Target: **Sunday, December 20, 2026**. Follow progress on the
[Roadmap: Dec 20 milestone](https://github.com/ArtelTroyard/nova-display/milestone/1), or see
every task with its status and priority on the **[project board](https://github.com/users/ArtelTroyard/projects/3)**.
The reliability fixes are the priority for that date; the new features are best effort and will
arrive in a later feature release after 1.0.0 has been tested on a live server.

**Done so far** (as of December 11, 2026)

| Change | What it did |
|---|---|
| [#3](https://github.com/ArtelTroyard/nova-display/issues/3), [#7](https://github.com/ArtelTroyard/nova-display/pull/7) | Added the Nova Display settings, including the queue limits, to the generated `config.toml` |
| [#6](https://github.com/ArtelTroyard/nova-display/pull/6) | Removed bStats usage statistics from the Paper / Folia plugin |
| [#8](https://github.com/ArtelTroyard/nova-display/pull/8), [#14](https://github.com/ArtelTroyard/nova-display/issues/14), [#15](https://github.com/ArtelTroyard/nova-display/pull/15) | Connected release publishing to the Nova Display CurseForge page, with uploads switched off until 1.0.0 passes its live server test |
| [#9](https://github.com/ArtelTroyard/nova-display/pull/9) | Added the AI disclosure to the README |
| [#16](https://github.com/ArtelTroyard/nova-display/issues/16) ([#17](https://github.com/ArtelTroyard/nova-display/pull/17), [#18](https://github.com/ArtelTroyard/nova-display/pull/18)) | Built the tabbed display menu: Playback, Access & sync, Advanced and Moderation tabs, the queue list with Skip, and Remove sync |

**Reliability fixes**

| Issue | What it fixes |
|---|---|
| [#1](https://github.com/ArtelTroyard/nova-display/issues/1) | Short or newly uploaded videos can freeze past their end |
| [#2](https://github.com/ArtelTroyard/nova-display/issues/2) | YouTube "station" streams stutter more than normal live streams |
| [#5](https://github.com/ArtelTroyard/nova-display/issues/5) | Restore the native video decoder for Intel Macs |

**New features**

| Issue | What it adds |
|---|---|
| [#10](https://github.com/ArtelTroyard/nova-display/issues/10) | UI color presets, so you can pick a panel color instead of the fixed Nova red |
| [#11](https://github.com/ArtelTroyard/nova-display/issues/11) | Open the Admin screen from Mod Menu (operators only) |
| [#12](https://github.com/ArtelTroyard/nova-display/issues/12) | Server-wide lockout: one switch that stops non-staff players from placing or changing displays |
| [#13](https://github.com/ArtelTroyard/nova-display/issues/13) | Optional speakers, placed by command, that play a display's audio from another spot (normal audio stays the default) |

**Project housekeeping**

| Issue | What it covers |
|---|---|
| [#4](https://github.com/ArtelTroyard/nova-display/issues/4) | Replace the composed UI images with real in-game screenshots |

Have an idea or found a bug? See [[Reporting Bugs]].
