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
A known issue in 1.0.0 ([#37](https://github.com/ArtelTroyard/nova-display/issues/37)): the range is ignored while **3D audio** is on. Until it's
fixed, set 3D audio to **Off** in the Playback tab and the range works again.

## Linked displays don't pause or power off together
A known issue in 1.0.0 ([#39](https://github.com/ArtelTroyard/nova-display/issues/39)): a Sync Group only follows a newly played video, not pause,
unpause or power, and a **Locked** display refuses the sync. Set both displays to a less strict
access level and play the video again to bring them back in step.

## The server log says "No releases found on GitHub"
Harmless. The update checker only counts full releases, and Nova Display 1.0.0 is still a pre-release.

## Intel Macs
Video plays normally, through the bundled FFmpeg player. The 1.0.0 files don't include the faster
native decoder for Intel Macs. It has been restored and ships with the next release
([#5](https://github.com/ArtelTroyard/nova-display/issues/5)).

## Reporting a bug
See [[Reporting Bugs]]: report it on the [GitHub issue tracker](https://github.com/ArtelTroyard/nova-display/issues).
