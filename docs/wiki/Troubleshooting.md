# Troubleshooting

## A display freezes, then catches up on its own
**Update to 1.0.1.** It recovers much faster and no longer hangs on the last frame.

If it still happens, [report it](Reporting-Bugs) with your client's `logs/latest.log`. Freshly uploaded
YouTube videos are a known trigger: YouTube is still processing them, and some of the links it hands
out are unreliable for a while. Details: [#1](https://github.com/ArtelTroyard/nova-display/issues/1).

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

## `/display admin` does nothing
**Check that you have `novadisplay.delete.others`** (operators have it by default) and that the server
is running Nova Display too.

## Linking two displays fails
**Read the chat message: it says which rule stopped the link.**

- The displays must touch or sit exactly one wall block apart.
- Neither can already be linked.
- You may be at your Sync Group limit (2 by default).
- Naming the other display needs `novadisplay.remote` (operators by default), and you must be allowed to
  link both displays.

## Audio range doesn't change how far a display can be heard
**Update to 1.0.1.** If you stay on 1.0.0, set 3D audio to **Off** in the Playback tab and the range
works again.

In 1.0.0, the range is ignored while **3D audio** is on ([#37](https://github.com/ArtelTroyard/nova-display/issues/37)).

## Linked displays don't pause or power off together
**Update to 1.0.1.** If you stay on 1.0.0, set both displays to a less strict access level and play the
video again to bring them back in step.

In 1.0.0, a Sync Group only follows a newly played video, not pause, unpause or power, and a **Locked**
display refuses the sync ([#39](https://github.com/ArtelTroyard/nova-display/issues/39)).

## Fabric 1.18.2 or an older Paper server won't start Nova Display
- **Paper older than 1.21.11:** update the plugin. 1.0.1 runs on Paper 1.20.1 and newer. The 1.0.0
  plugin asked for API version 1.21.11, so older Paper refused it ([#106](https://github.com/ArtelTroyard/nova-display/issues/106)).
- **Fabric 1.18.2 dedicated server:** use the full Fabric API jar from Modrinth or CurseForge. A
  `NoClassDefFoundError` for a Fabric API networking class at startup means the jar is incomplete: the
  `fabric-api-0.77.0+1.18.2` jar on Fabric's own Maven is a small stub without the API modules
  ([#107](https://github.com/ArtelTroyard/nova-display/issues/107)).

## Intel Macs
**Update to 1.0.1**, which brings back the faster native video decoder ([#5](https://github.com/ArtelTroyard/nova-display/issues/5)). On 1.0.0, video
still plays through the bundled FFmpeg player, just without that decoder.

## Reporting a bug
See [[Reporting Bugs]]: report it on the [GitHub issue tracker](https://github.com/ArtelTroyard/nova-display/issues).
