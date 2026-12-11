# Troubleshooting

## A display freezes, then catches up on its own
The player on your client detects stalls and recovers, but it can take long enough to look broken.
Freshly uploaded YouTube videos are a known trigger: YouTube is still processing them, and some of
the links it hands out are unreliable for a while. Improving this is the focus of the next
release. If it happens, send your client's `logs/latest.log` with the report.

## YouTube "station" videos buffer more than normal live streams
Known; also being looked at for the next release. A regular live channel playing the same content is usually
smoother in the meantime.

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

## The server log says "No releases found on GitHub"
Harmless: the update checker found no published release on this fork yet.

## Intel Macs
Video plays normally, through the bundled FFmpeg player. Builds from Nova Display 1.0.0 on don't include the
faster native decoder for Intel Macs, because the toolchain no longer supports that platform.

## Reporting a bug
See [[Reporting Bugs]]: report it on the [GitHub issue tracker](https://github.com/ArtelTroyard/nova-display/issues).
