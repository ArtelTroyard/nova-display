# Next reliability release: brainstorm notes (paused)

> "The next reliability release" below means the first patch after Nova Display 1.0.0; "the next
> feature release" means the first minor release after it. No version number is given to either
> until 1.0.0 has passed its live-server test.

Status: paused until 1.0.0 is live and hand-tested. Not yet a design: approaches still to be laid
out and picked. Resume from "Next step" below.

## Versioning (decided)
- Patch releases for fixes and tweaks; minor releases for feature drops.
- The next reliability release is reliability only. Feature ideas below wait for the next feature
  release or later.
- Tags without a leading `v` (release.yml, inherited from the original, publishes to the original
  project's Modrinth / CurseForge on `v*` tags).

## Problem 1: a display freezes past its video's end (seen on the original Dream Displays)
- Alone on a server with 6 displays, 5 within render distance; two of them back to back.
- A brand-new (just uploaded) 10-second YouTube clip froze on one of the back-to-back pair while the
  other kept playing. It recovered on its own after roughly 30 s or less.
- Read so far: one neighbour froze and the other didn't, so the server's shared clock is unlikely;
  points at the per-display client player. Dream Displays always looped, so a hung loop restart fits.
- Lead: freshly uploaded YouTube videos are still being processed; some formats aren't ready and
  their URLs can be flaky, so a player that picks one can stall until a retry.
- Existing stall handling to audit: AudioMasterClock (STALL_TAKEOVER_NANOS = 750 ms),
  FramePrebuffer, FramePipe drop/wait logic, NativeVideoFramePipe EOF handling.

## Problem 2: YouTube "station" videos stutter
- Same content (Trans-Siberian Orchestra) buffered much more as a "station" video than as a normal
  live channel. Viewer counts unknown.
- Lead: stations are delivered differently from regular live broadcasts; the player may be
  choosing a poor format/protocol for them.

## Proposed definition of fixed (from the conversation, not yet confirmed as design)
- A stalled display recovers within a few seconds, not long enough to look broken.
- A freeze leaves a clear trace in the log.
- Station videos play about as smoothly as a regular live stream.

## Constraints
- YouTube playback can't be reproduced from GitHub-hosted runners (YouTube blocks datacenter
  traffic), so testing happens on the user's own server and client, plus browser checks with a
  secondary YouTube account (keep it off the user's main account).
- The user hand-tests every alpha build before release.

## Small candidates for the next reliability release found since
- The generated config.toml doesn't list the Nova Display settings (`display.max_links_per_player`,
  `display.max_queue_size`); admins only learn of them from the wiki. Add them to the bundled
  template.

## Later (next feature release or after), raised in the same conversation
- UI color presets (colors are hard-coded consts in UiTheme today, ~30 of them).
- Admin screen reachable from Mod Menu (Fabric already has a Mod Menu entry that opens the Cloth
  Config settings; needs a landing page with Settings / Admin, Admin only for ops on a Nova Display server).
- Server-wide admin control and lockout, for RP servers and broadcast-heavy servers.
- Speakers as separate audio emitters, command-placed like displays, optional (no speaker = current
  audio). Note: the audio engine already has raycast occlusion and reverb (VoxelProbe).
- A rewrite in another language was considered: video decoding is already Rust + FFmpeg; the
  Kotlin layer is required by Minecraft. Targeted fixes over a rewrite.

## Next step
Lay out the approaches for the next reliability release (e.g. targeted fixes from a code audit, better freeze
diagnostics plus faster stall recovery, a reproduction harness) and have the user pick one.
