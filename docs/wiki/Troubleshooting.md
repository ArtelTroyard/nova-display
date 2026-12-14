# Troubleshooting

## A display freezes, then catches up on its own
The player on your client detects stalls and recovers, but it can take long enough to look broken.
Freshly uploaded YouTube videos are a known trigger: YouTube is still processing them, and some of
the links it hands out are unreliable for a while. Improving this is the focus of the next
release ([#1](https://github.com/ArtelTroyard/nova-display/issues/1)). If it happens, send your client's `logs/latest.log` with the report.

## YouTube "station" videos buffer more than normal live streams
A known issue, also planned for the next release ([#2](https://github.com/ArtelTroyard/nova-display/issues/2)).
Until then, a regular live channel playing the same content is usually smoother.

## Nobody else sees my display / players are told to install the mod
Every player needs Nova Display on their client. The chat message links them to the
[Releases page](https://github.com/ArtelTroyard/nova-display/releases).

## I can't change a display's settings
Its **Access** level doesn't include you (see [[Using Displays]]), or it is set to **Server Staff**,
which locks out even the owner. Ask a staff member.

## `/display admin` does nothing
You need `dreamdisplays.delete.others` (operators have it by default), and the server has to be
running Nova Display too.

## Linking two displays fails
They must touch or sit exactly one wall block apart, neither can already be linked, and you may be
at your Sync Group limit (2 by default). The chat message says which.

## Audio range doesn't change how far a display can be heard
A known issue in 1.0.0 ([#37](https://github.com/ArtelTroyard/nova-display/issues/37)): the range is ignored while **3D audio** is on. It's fixed
for 1.0.1. Until then, set 3D audio to **Off** in the Playback tab and the range works again.

## Linked displays don't pause or power off together
A known issue in 1.0.0 ([#39](https://github.com/ArtelTroyard/nova-display/issues/39)): a Sync Group only follows a newly played video, not pause,
unpause or power, and a **Locked** display refuses the sync. It's fixed for 1.0.1. Until then, set
both displays to a less strict access level and play the video again to bring them back in step.

## Fabric 1.18.2 or an older Paper server won't start Nova Display
Two known issues in the 1.0.0 files, found by the automated server boot tests
([PR 96](https://github.com/ArtelTroyard/nova-display/pull/96)):

- The Fabric 1.18.2 jar stops a dedicated server at startup with a `NoClassDefFoundError` for a
  Fabric API networking class ([#107](https://github.com/ArtelTroyard/nova-display/issues/107)).
  Fabric 1.19.4 and newer, and Forge 1.18.2, start normally.
- The Paper plugin only loads on Paper 1.21.11 and newer
  ([#106](https://github.com/ArtelTroyard/nova-display/issues/106)). Paper 1.20.1 refuses it because
  the plugin asks for API version 1.21.11; older Paper versions are expected to refuse it the same way.

Until a fix ships, use Forge for a 1.18.2 server, and run the Paper plugin on Paper 1.21.11 or newer.

## Intel Macs
Video plays normally, through the bundled FFmpeg player. The 1.0.0 files don't include the faster
native decoder for Intel Macs. It has been restored and ships with 1.0.1
([#5](https://github.com/ArtelTroyard/nova-display/issues/5)).

## Reporting a bug
See [[Reporting Bugs]]: report it on the [GitHub issue tracker](https://github.com/ArtelTroyard/nova-display/issues).
