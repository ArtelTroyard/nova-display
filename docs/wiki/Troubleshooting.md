# Troubleshooting

## A display freezes, then catches up on its own
The player on your client detects stalls and recovers, but it can take long enough to look broken.
Freshly uploaded YouTube videos are a known trigger: YouTube is still processing them, and some of
the links it hands out are unreliable for a while. 1.0.1 recovers much faster and no longer hangs on
the last frame ([#1](https://github.com/ArtelTroyard/nova-display/issues/1)), so update first. If it still happens, send your client's
`logs/latest.log` with the report.

## YouTube "station" videos buffer more than normal live streams
A known issue, planned for 1.0.2 ([#2](https://github.com/ArtelTroyard/nova-display/issues/2)).
Until then, a regular live channel playing the same content is usually smoother.

## Nobody else sees my display / players are told to install the mod
Every player needs Nova Display on their client. The chat message links them to the
[Releases page](https://github.com/ArtelTroyard/nova-display/releases).

## I can't change a display's settings
Its **Access** level doesn't include you (see [[Using Displays]]), or it is set to **Server Staff**,
which locks out even the owner. Ask a staff member.

## `/display admin` does nothing
You need `novadisplay.delete.others` (operators have it by default), and the server has to be
running Nova Display too.

## Linking two displays fails
They must touch or sit exactly one wall block apart, neither can already be linked, and you may be
at your Sync Group limit (2 by default). The chat message says which.

## Audio range doesn't change how far a display can be heard
A known issue in 1.0.0 ([#37](https://github.com/ArtelTroyard/nova-display/issues/37)): the range is ignored while **3D audio** is on.
It's fixed in 1.0.1, so update. If you stay on 1.0.0, set 3D audio to **Off** in the Playback tab and
the range works again.

## Linked displays don't pause or power off together
A known issue in 1.0.0 ([#39](https://github.com/ArtelTroyard/nova-display/issues/39)): a Sync Group only follows a newly played video, not pause,
unpause or power, and a **Locked** display refuses the sync. It's fixed in 1.0.1, so update. If you
stay on 1.0.0, set both displays to a less strict access level and play the video again to bring
them back in step.

## Fabric 1.18.2 or an older Paper server won't start Nova Display
- **Paper older than 1.21.11:** the 1.0.0 plugin asked for API version 1.21.11, so older Paper
  refused it. 1.0.1 runs on Paper 1.20.1 and newer
  ([#106](https://github.com/ArtelTroyard/nova-display/issues/106)): update the plugin.
- **Fabric 1.18.2 dedicated server:** a `NoClassDefFoundError` for a Fabric API networking class at
  startup means the server has an incomplete Fabric API jar. The `fabric-api-0.77.0+1.18.2` jar on
  Fabric's own Maven is a small stub without the API modules. Use the full jar from Modrinth or
  CurseForge ([#107](https://github.com/ArtelTroyard/nova-display/issues/107)).

## Intel Macs
Since 1.0.1, Intel Macs get the native video decoder again
([#5](https://github.com/ArtelTroyard/nova-display/issues/5)). On 1.0.0, video still plays through
the bundled FFmpeg player, just without the faster native decoder: update to 1.0.1.

## Reporting a bug
See [[Reporting Bugs]]: report it on the [GitHub issue tracker](https://github.com/ArtelTroyard/nova-display/issues).
