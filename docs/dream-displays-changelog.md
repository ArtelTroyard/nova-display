# Dream Displays update history

Nova Display is built on [Dream Displays](https://github.com/arnodoelinger/dreamdisplays) by
arnodoelinger. It forked from **Dream Displays 1.10.12**, so the last few Dream Displays updates
are kept here for reference: they describe the code Nova Display started from. These are the
original project's notes, not Nova Display releases, and their issue links go to the original
project's tracker.

Nova Display's own updates are in [CHANGELOG.md](../CHANGELOG.md). The full Dream Displays history,
back to its first release, is on the
[original project](https://github.com/arnodoelinger/dreamdisplays/blob/main/CHANGELOG.md).

## Dream Displays 1.10.12

### Highlights

- Added experimental support for Minecraft 26.4
- New rendering system: it's faster, more stable, and supports more shader packs
- Displays near the edge of the display distance stay silent
- Fixed minor audio and packet issues
- Fixed Google Drive issues
- Codebase improvements

### Client

#### Features

- Added experimental support for Minecraft 26.4
- Displays hidden behind terrain are no longer drawn, which saves performance with many displays around
- GPU video conversion now also works on Minecraft 26.3 and with `Iris` / `Oculus` shader packs
- Displays near the edge of the display distance are now silent and fade in as you get closer, so you no longer hear every display around you at once

#### Improvements

- New rendering system
- Direct support for `Iris`, `Oculus`, `Sodium`, `Embeddium` and `Rubidium`
- `NeoForge` 26.3 now runs on the stable `NeoForge` release
- Google Drive now shows a clear error when it refuses to serve a file
- Codebase improvements

#### Fixes

- Fixed no audio on some Linux setups where `Java` picked the wrong output device ([#130](https://github.com/arnodoelinger/dreamdisplays/issues/130))
- Fixed 3D audio coming from the opposite side on 1.20.1 and below ([#289](https://github.com/arnodoelinger/dreamdisplays/issues/289))
- Fixed Google Drive videos buffering, freezing or stopping after a minute, especially large files ([#290](https://github.com/arnodoelinger/dreamdisplays/issues/290))
- Fixed Google Drive videos showing 0:00 as their length and not being seekable
- The mod now retries its handshake if the server misses it, so it is detected reliably ([#294](https://github.com/arnodoelinger/dreamdisplays/issues/294))
- Switched on stable `FFmpeg` 9.1 release ([#292](https://github.com/arnodoelinger/dreamdisplays/issues/292))

### Server

#### Features

- Added experimental support for Minecraft 26.4

#### Improvements

- Codebase improvements

#### Fixes

- Fixed players with the mod sometimes being told to install it ([#294](https://github.com/arnodoelinger/dreamdisplays/issues/294))

## Dream Displays 1.10.11

### Highlights

- Fixed the "FFmpeg binary not available" error on fresh installs
- `Bilibili` videos now more stable
- API: improvements to display transforms and display boxes
- Minor improvements and fixes

### Client

#### Features

- API: added `DreamDisplays.transforms`: an addon says where a display really is
- API: added `DisplayBox` (the blocks of a display) and `DisplayTransform`
- API: added `Display.box`, `Display.transform`, `Display.pose` and `Display.distanceTo(...)`
- API: `DreamDisplays.placements`, `PlacementTransform` and `DisplayGeometry` are deprecated in favor of
  `DreamDisplays.transforms`, `DisplayTransform` and `DisplayBox`

#### Improvements

- `Apple Silicon` Macs now get an `FFmpeg` build with HTTPS support
- Better error message when `Windows Smart App Control` blocks `FFmpeg`
- Downloaded `FFmpeg` and `Deno` builds are now verified before use
- Browser cookies (when enabled) are now only used for `YouTube`
- API: `DreamDisplays.displays.near(...)` now measures to a display's nearest block where it really is

#### Fixes

- Fixed the "FFmpeg binary not available" error on fresh installs
- Fixed `Bilibili` videos failing to play when resolved to unstable nodes
- Fixed the in-process `FFmpeg` libraries failing to download on `Windows` and `Linux`
- Fixed clicks missing displays that an addon has moved

### Server

#### Features

- API: added `DreamDisplaysServer.transforms`: displays an addon has moved are sent to the players near where they
  really are
- API: added `ServerDisplay.box`, `transform`, `pose`, `distanceTo(...)` and `moveTo(world, box)`, and
  `ServerDisplays.create(owner, world, box)`
- API: added `DisplayVeto.Cleanup`: plugins can keep a display that would be removed because its blocks are gone
- API: `ServerDisplay.moveTo(...)`, `ServerDisplays.create(...)`, and `ServerDisplay.x`, `y` and `z`, are deprecated
  in favor of the `DisplayBox`

#### Improvements

- API: `DreamDisplaysServer.displays.near(...)` now measures to a display's nearest block where it really is,
  not to its center
- Reports now require being near the display and are rate-limited per player
- Outdated-client notices are rate-limited, so a client can no longer flood the server log
- Malformed packets from a client no longer flood the server log

#### Fixes

- Fixed how the proxy plugin handles plugin messages on `Velocity` and `BungeeCord` networks
- Fixed reports failing to send for displays with very long video links

## Dream Displays 1.10.10

### Highlights

- "Made for kids" and other restricted `YouTube` videos now play
- `Bilibili` videos now play in 1080p without logging in
- Fixed a crash on `Forge` when `Kotlin for Forge` is installed
- Fixed a crash on `Linux` systems with an old `libva`

### Client

#### Improvements

- `yt-dlp` now gets a JavaScript runtime, which some `YouTube` videos need before they unlock their formats
- `Bilibili` videos now unlock 1080p without logging in
- Updated dependencies, including `Gradle` to 9.9.2

#### Fixes

- Fixed "made for kids" `YouTube` videos never playing
- "Made for kids" `YouTube` videos now prefer DASH streams over muxed HLS
- Fixed an incompatibility with `Kotlin for Forge` that crashed the game on `Forge`
- Fixed the game crashing on `Linux` when hardware decoding is enabled and the system `libva` lacks `vaMapBuffer2`;
  VAAPI is now skipped there

### Server

No changes.
