# Roadmap

Follow every task with its status, priority and target date on the
**[project board](https://github.com/users/ArtelTroyard/projects/3)**. 1.0.0 passed its
[live server test](https://github.com/ArtelTroyard/nova-display/issues/32) on December 11, 2026.
The fixes below come from that test and earlier reports.

- **1.0.1**, the bug-fix patch: released Wednesday, December 23, 2026, after alpha builds from December 14. Its GitHub files were replaced on December 24 with a hotfix for rapid screen flashing with shader packs
- **1.0.2**, a follow-up patch: target Friday, January 8, 2027, or earlier if it is ready. Its test builds are on the [releases page](https://github.com/ArtelTroyard/nova-display/releases)
- **Planned features**: everything for later. A feature gets a version number once it's picked for a release

Version numbers are X.Y.Z, based on [SemVer](https://semver.org):

- **X** changes for a big overhaul, or when something old stops working
- **Y** changes when players or server owners can do something they couldn't do before
- **Z** changes for fixes, and for tweaks or moves of things that already exist

Test builds end in `-beta.N`. After 1.0.2, a hotfix for a full release adds a fourth number, such as X.Y.Z.1.

**In 1.0.0** (December 11, 2026)

| Change | What it did |
|---|---|
| [#3](https://github.com/ArtelTroyard/nova-display/issues/3), [#7](https://github.com/ArtelTroyard/nova-display/pull/7) | Added the Nova Display settings, including the queue limits, to the generated `config.toml` |
| [#6](https://github.com/ArtelTroyard/nova-display/pull/6) | Removed bStats usage statistics from the Paper / Folia plugin |
| [#9](https://github.com/ArtelTroyard/nova-display/pull/9) | Added the AI disclosure to the README |
| [#16](https://github.com/ArtelTroyard/nova-display/issues/16) | The tabbed display menu: four tabs, the queue list with Skip, and Remove sync |

**In 1.0.1** (December 23, 2026)

| Issue | What it fixes |
|---|---|
| [#1](https://github.com/ArtelTroyard/nova-display/issues/1) | Short or newly uploaded videos can freeze past their end |
| [#5](https://github.com/ArtelTroyard/nova-display/issues/5) | Restore the native video decoder for Intel Macs |
| [#30](https://github.com/ArtelTroyard/nova-display/issues/30) | `/display list mine` and `list sync` ignore the page number on Fabric, NeoForge and Forge |
| [#31](https://github.com/ArtelTroyard/nova-display/issues/31) | The in-game `/display help` shows the wrong command syntax |
| [#36](https://github.com/ArtelTroyard/nova-display/issues/36) | Move the internal `dreamdisplays` folders and permission names to Nova's own, with an automatic migration |
| [#37](https://github.com/ArtelTroyard/nova-display/issues/37) | Audio range has no effect while 3D audio is on |
| [#39](https://github.com/ArtelTroyard/nova-display/issues/39) | Linked displays don't follow pause or power, and locked displays refuse a sync |
| [#40](https://github.com/ArtelTroyard/nova-display/issues/40) | A synced display starts a new video at the previous video's time |
| [#48](https://github.com/ArtelTroyard/nova-display/issues/48) | A second Sync Group sometimes doesn't stay in sync |
| [#122](https://github.com/ArtelTroyard/nova-display/issues/122) to [#131](https://github.com/ArtelTroyard/nova-display/issues/131) | The display menu doesn't match the renders, plus menu bugs: the Queue, Admin switches, Broadcast Access and powered-off displays playing audio |
| [#41](https://github.com/ArtelTroyard/nova-display/issues/41) | The Up next row overflows the menu (it now has its own Queue tab) |
| [#136](https://github.com/ArtelTroyard/nova-display/issues/136) | Video search is missing from the Playback tab at large GUI scales |
| [#139](https://github.com/ArtelTroyard/nova-display/issues/139) | A synced display freezes or keeps reopening the stream |
| [#140](https://github.com/ArtelTroyard/nova-display/issues/140) | The Everyone access level is missing |
| [#101](https://github.com/ArtelTroyard/nova-display/issues/101) | The server remembers display owners' names, so the Admin screen's owner column is never blank |
| [#141](https://github.com/ArtelTroyard/nova-display/issues/141) | Loop and Quality are hard to reach on the Playback tab (now next to the Preview title) |
| [#147](https://github.com/ArtelTroyard/nova-display/issues/147) | YouTube videos stall, or stop and start over about every minute |
| [#148](https://github.com/ArtelTroyard/nova-display/issues/148) | Private, removed or age-restricted YouTube videos don't say why they can't play |
| [#149](https://github.com/ArtelTroyard/nova-display/issues/149) | Sync Groups don't share the playback mode, volume, quality, brightness, Loop, Audio range or the Admin screen's switches |
| [#150](https://github.com/ArtelTroyard/nova-display/issues/150) | The volume slider doesn't show its level as a number |
| [#157](https://github.com/ArtelTroyard/nova-display/pull/157) | A display that fails to load now says **Failed to load** on screen, and a video that hasn't started after a minute counts as failed instead of loading forever |

The December 23 release replaces the earlier alpha builds. If one of these still happens on 1.0.1, please say so on its issue.

1.0.1 also brought the redesigned display menu, the Nova Display branding pass ([#82](https://github.com/ArtelTroyard/nova-display/issues/82)) with the new logo, mod icon and page artwork, the Paper 1.20.1 fix ([#106](https://github.com/ArtelTroyard/nova-display/issues/106)), complete translations in 11 more languages, and the fixes from its own live test: picture-in-picture no longer opens by itself, and Windows keeps its faster video decoder after an update. The [changelog](https://github.com/ArtelTroyard/nova-display/blob/main/CHANGELOG.md) has the full list.

**Fixes for 1.0.2**

| Issue | What it fixes |
|---|---|
| [#2](https://github.com/ArtelTroyard/nova-display/issues/2) | YouTube "station" streams stutter more than normal live streams (needs a reproduction) |
| [#50](https://github.com/ArtelTroyard/nova-display/issues/50) | The video picker's scrollbar jumps while dragging |
| [#38](https://github.com/ArtelTroyard/nova-display/issues/38) | Enable all on the Admin screen doesn't restart displays that were playing |
| [#100](https://github.com/ArtelTroyard/nova-display/issues/100) | A black screen shows at the end of a looping video before it restarts |
| [#137](https://github.com/ArtelTroyard/nova-display/issues/137) | Hover info panels don't show in game |
| [#42](https://github.com/ArtelTroyard/nova-display/issues/42) | Long hover hints run off the screen (can only be checked once #137 is fixed) |
| [#179](https://github.com/ArtelTroyard/nova-display/issues/179) | `/display video`, `loop` and `audiorange` don't change the linked display |
| [#180](https://github.com/ArtelTroyard/nova-display/issues/180) | Linked displays show slightly different pictures while paused |
| [#181](https://github.com/ArtelTroyard/nova-display/issues/181) | The menu preview shows a slightly later picture than the display while paused |
| [#175](https://github.com/ArtelTroyard/nova-display/issues/175) | The pop-out close and resize buttons are hard to see on some videos |
| [#183](https://github.com/ArtelTroyard/nova-display/issues/183) | One YouTube cut-off can use up all the recovery tries |
| [#184](https://github.com/ArtelTroyard/nova-display/issues/184) | Displays seem missing if the old database can't be renamed during the update to 1.0.1 |
| [#185](https://github.com/ArtelTroyard/nova-display/issues/185) | Old `dreamdisplays.*` wildcard grants may not work on Paper |
| [#189](https://github.com/ArtelTroyard/nova-display/issues/189) | Regular players can't link their own displays |
| [#190](https://github.com/ArtelTroyard/nova-display/issues/190) | The Queue tab's hint shows a command that doesn't work |
| [#192](https://github.com/ArtelTroyard/nova-display/issues/192) | A display seen for the first time can stay on its loading bar |
| [#197](https://github.com/ArtelTroyard/nova-display/issues/197) | Controls stay active after a player loses staff rights, and the display goes out of sync for them |

1.0.2 also makes the Admin screen and menu easier to use:

| Issue | What it adds |
|---|---|
| [#43](https://github.com/ArtelTroyard/nova-display/issues/43) | Clickable rows on the Admin screen (display names and working switches are already in 1.0.1) |
| [#102](https://github.com/ArtelTroyard/nova-display/issues/102) | Open a display's details from the Admin screen |
| [#12](https://github.com/ArtelTroyard/nova-display/issues/12) | Server-wide lockout: one switch that stops non-staff players from placing or changing displays |
| [#138](https://github.com/ArtelTroyard/nova-display/issues/138) | Turn the server-wide lockout for display changes on or off from the Admin screen |
| [#46](https://github.com/ArtelTroyard/nova-display/issues/46) | Video titles in the queue list |
| [#163](https://github.com/ArtelTroyard/nova-display/issues/163) | Audio range by exact number with a softer fade, and correct 3D audio for displays behind you |
| [#142](https://github.com/ArtelTroyard/nova-display/issues/142) | Show the full video title when hovering a search result |
| [#143](https://github.com/ArtelTroyard/nova-display/issues/143) | A tip when adding to the queue while Loop is on |
| [#194](https://github.com/ArtelTroyard/nova-display/issues/194) | A clearer Report button, or none: whether to explain it better, extend it or remove it |

**Planned features** (no version numbers yet, and the list can change)

*Higher priority*

| Issue | What it adds |
|---|---|
| [#79](https://github.com/ArtelTroyard/nova-display/issues/79) | Mod Menu becomes a required dependency on Fabric |
| [#53](https://github.com/ArtelTroyard/nova-display/issues/53) | A now-playing card when you look at a display |
| [#54](https://github.com/ArtelTroyard/nova-display/issues/54) | Favorites and history in the video picker |
| [#55](https://github.com/ArtelTroyard/nova-display/issues/55) | A mute-nearest keybind and a master Nova volume |
| [#11](https://github.com/ArtelTroyard/nova-display/issues/11) | Open the Admin screen from Mod Menu (operators only) |
| [#61](https://github.com/ArtelTroyard/nova-display/issues/61) | Search, filters and teleport on the Admin screen |
| [#63](https://github.com/ArtelTroyard/nova-display/issues/63) | Control a display's queue from the Admin screen |
| [#103](https://github.com/ArtelTroyard/nova-display/issues/103) | Server-wide video controls on the Admin screen |
| [#52](https://github.com/ArtelTroyard/nova-display/issues/52) | Shuffle and repeat-all for the queue (playlist links are planned for 1.0.2) |
| [#60](https://github.com/ArtelTroyard/nova-display/issues/60) | An activity log for staff |

*Ideas*

| Issue | What it adds |
|---|---|
| [#44](https://github.com/ArtelTroyard/nova-display/issues/44) | Powering a display off resets its player instead of only pausing it |
| [#47](https://github.com/ArtelTroyard/nova-display/issues/47) | A refreshed loading bar, error screen and menu header (the menu header and loading bar are done in 1.0.1) |
| [#158](https://github.com/ArtelTroyard/nova-display/issues/158) | Playback tab controls that match the UI renders |
| [#45](https://github.com/ArtelTroyard/nova-display/issues/45) | Owners can whitelist players on a Locked display |
| [#10](https://github.com/ArtelTroyard/nova-display/issues/10) | UI color presets |
| [#59](https://github.com/ArtelTroyard/nova-display/issues/59) | An idle screen when nothing is playing |
| [#71](https://github.com/ArtelTroyard/nova-display/issues/71) | `/display` commands from command blocks |
| [#56](https://github.com/ArtelTroyard/nova-display/issues/56) | Vote to skip a video |
| [#57](https://github.com/ArtelTroyard/nova-display/issues/57) | Players can request videos for a display |
| [#62](https://github.com/ArtelTroyard/nova-display/issues/62) | Staff can temporarily restrict a player from displays |
| [#64](https://github.com/ArtelTroyard/nova-display/issues/64) | An in-game report inbox |
| [#67](https://github.com/ArtelTroyard/nova-display/issues/67) | Staff can preview a display from the Admin screen |
| [#72](https://github.com/ArtelTroyard/nova-display/issues/72) | Developer API events |
| [#74](https://github.com/ArtelTroyard/nova-display/issues/74) | Pause decoding when nobody can see a display |
| [#75](https://github.com/ArtelTroyard/nova-display/issues/75) | Lower video quality for far-away displays |
| [#76](https://github.com/ArtelTroyard/nova-display/issues/76) | Preload the next queued video for a gapless queue |
| [#83](https://github.com/ArtelTroyard/nova-display/issues/83) | Displays turn themselves off after sitting idle, and resume when a player comes back |

*Stretch goals*

| Issue | What it adds |
|---|---|
| [#65](https://github.com/ArtelTroyard/nova-display/issues/65) | Transfer a display to another owner |
| [#66](https://github.com/ArtelTroyard/nova-display/issues/66) | Limits for video length and livestreams |
| [#70](https://github.com/ArtelTroyard/nova-display/issues/70) | Display setting presets |
| [#78](https://github.com/ArtelTroyard/nova-display/issues/78) | A debug overlay for displays |

*Audio and file size*

| Issue | What it adds |
|---|---|
| [#169](https://github.com/ArtelTroyard/nova-display/issues/169) | An Advanced 3D audio level that sounds clearly better than today's |
| [#167](https://github.com/ArtelTroyard/nova-display/issues/167) | Walls and doors that block a display's sound, depending on the material |
| [#151](https://github.com/ArtelTroyard/nova-display/issues/151) | A smaller mod file |

*Large*

| Issue | What it adds |
|---|---|
| [#69](https://github.com/ArtelTroyard/nova-display/issues/69) | Bigger Sync Groups and video walls |
| [#77](https://github.com/ArtelTroyard/nova-display/issues/77) | One shared decoder for synced displays |
| [#58](https://github.com/ArtelTroyard/nova-display/issues/58) | Captions under the screen |
| [#73](https://github.com/ArtelTroyard/nova-display/issues/73) | Floor and ceiling screens |
| [#13](https://github.com/ArtelTroyard/nova-display/issues/13) | Sound from more than two points per display, so the planned add-on [Nova Audio](https://github.com/ArtelTroyard/nova-audio) can add speakers you place in the world (normal audio stays as it is) |

*Bigger work that needs a lot of testing*

| Issue | What it adds |
|---|---|
| [#91](https://github.com/ArtelTroyard/nova-display/issues/91) | Theater mode: anyone who clicks a theater display can watch it fullscreen, and the show runs from a separate controller |
| [#84](https://github.com/ArtelTroyard/nova-display/issues/84) | Venue Mode for staff-run events |
| [#85](https://github.com/ArtelTroyard/nova-display/issues/85) | Curated server channels |
| [#87](https://github.com/ArtelTroyard/nova-display/issues/87) | World-aware media scenes (design first) |
| [#88](https://github.com/ArtelTroyard/nova-display/issues/88) | Angled screens |
| [#89](https://github.com/ArtelTroyard/nova-display/issues/89) | Audio zones and acoustic profiles for venues |
| [#90](https://github.com/ArtelTroyard/nova-display/issues/90) | Staff can flag a display with a content warning |

Have an idea or found a bug? See [[Reporting Bugs]].
