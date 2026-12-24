# Troubleshooting

Fixes for **Nova Display 1.0.1**. On an older version, update the server and every client first: see
[Fixed in 1.0.1](#fixed-in-101).

## A display stays on its loading bar
**Open its menu and press Play.** This can happen the first time you see a display
([#192](https://github.com/ArtelTroyard/nova-display/issues/192)).

## A display freezes, then catches up on its own
**Wait about 15 seconds.** A video that stops partway restarts by itself.

If it keeps happening, [report it](Reporting-Bugs) with your client's `logs/latest.log`. Freshly uploaded
YouTube videos are a known trigger: YouTube is still processing them, and some of the links it hands
out are unreliable for a while. Details: [#1](https://github.com/ArtelTroyard/nova-display/issues/1).

## Shader packs: flashing or wrong colors
**If anything flashes, turn the shader pack off right away, or run `/display off` to hide all displays
for yourself.** Rapid flashing can be unsafe for people with photosensitive epilepsy. In Iris, **K**
turns shaders on and off unless you changed the key. `/display on` brings the displays back.

Nova Display is meant to work with shader packs, but there are too many packs, versions and settings
for us to test them all. Some may change how displays or the world around them look.

To find out whether the shader pack is involved:

1. Turn the shader pack off. If the problem stays, the pack isn't the cause.
2. If the problem went away and it was **not** flashing, try the pack's default settings, or another pack.
3. [Report it](Reporting-Bugs) with the shader pack's name and version, and your Iris, Oculus or
   OptiFine version. Don't bring flashing back just to record it: a description is enough.

## My displays are gone after updating from 1.0.0
**Don't delete anything: the old file isn't lost.** If another program had the old database open during
the first start, the server can start with an empty one.
[#184](https://github.com/ArtelTroyard/nova-display/issues/184) explains how to get your displays back.

## YouTube "station" videos buffer more than normal live streams
**Use a regular live channel that plays the same content**, which is usually smoother.

This is a known issue, planned for 1.0.2 ([#2](https://github.com/ArtelTroyard/nova-display/issues/2)).

## Nobody else sees my display / players are told to install the mod
**Every player needs Nova Display on their client.** The chat message links them to the
[Releases page](https://github.com/ArtelTroyard/nova-display/releases).

## I can't change a display's settings
**Ask the display's owner or a staff member.** The display's **Access** level doesn't include you (see
[[Using Displays]]). If it is set to **Server Staff**, even the owner is locked out, so only staff
can help.

## I don't see Region members or Report in the menu
**Both depend on the server.** Region members needs a Paper server with the separate WorldGuard plugin
([details](Using-Displays#region-members-and-worldguard)). Report needs an admin to turn it on
([details](Server-Admins#player-reports)).

## `/display admin` does nothing
**Check that you have `novadisplay.delete.others`** (operators have it by default) and that the server
is running Nova Display too.

## Linking two displays fails
**Read the chat message: it says which rule stopped the link.**

- The displays must touch or sit one wall block apart, in the same world. Staff can't skip this rule.
- Neither can already be linked.
- You may be at your Sync Group limit (2 by default).
- Naming the other display needs `novadisplay.remote` (operators by default), and you must be allowed to
  link both displays.

## Fabric 1.18.2 or an older Paper server won't start Nova Display
- **Paper older than 1.21.11:** update the plugin. 1.0.1 runs on Paper 1.20.1 and newer. The 1.0.0
  plugin asked for API version 1.21.11, so older Paper refused it ([#106](https://github.com/ArtelTroyard/nova-display/issues/106)).
- **Fabric 1.18.2 dedicated server:** use the full Fabric API jar from Modrinth or CurseForge. A
  `NoClassDefFoundError` for a Fabric API networking class at startup means the jar is incomplete: the
  `fabric-api-0.77.0+1.18.2` jar on Fabric's own Maven is a small stub without the API modules
  ([#107](https://github.com/ArtelTroyard/nova-display/issues/107)).

## Fixed in 1.0.1
If you see one of these, you're on an older version. Update the server and every client together.

| Problem in 1.0.0 | Details |
|---|---|
| Audio range is ignored while 3D audio is on | [#37](https://github.com/ArtelTroyard/nova-display/issues/37) |
| Linked displays don't pause or power off together | [#39](https://github.com/ArtelTroyard/nova-display/issues/39) |
| Intel Macs play video without the faster native decoder | [#5](https://github.com/ArtelTroyard/nova-display/issues/5) |

The [changelog](https://github.com/ArtelTroyard/nova-display/blob/main/CHANGELOG.md) lists every fix and
the known issues in 1.0.1.

## Reporting a bug
See [[Reporting Bugs]]: report it on the [GitHub issue tracker](https://github.com/ArtelTroyard/nova-display/issues).
