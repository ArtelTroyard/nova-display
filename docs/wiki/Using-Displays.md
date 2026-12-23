# Using displays

New to Nova Display? [[Quick Start]] covers building a display and playing your first video. This
page explains every tab and setting.

## The display menu

**Sneak + right-click** a display to open its menu. It has six tabs:

| Tab | What's there |
|---|---|
| [Playback](#playback-tab) | The player, Quality, Loop, search and suggestions |
| [Queue](#queue-tab) | The videos lined up to play next |
| [Access & sync](#access--sync-tab) | Playback mode, Access and the Sync Group |
| [Advanced](#advanced-tab) | Brightness, Powered, 3D audio and Audio range |
| [Owner](#owner-tab) | Report, Unlink and Delete |
| [Coming soon](#coming-soon-tab) | Features planned for a later release |

The **search box** at the end of the tab row filters the settings as you type and marks other tabs
that match. Every setting has a **↺** button that resets it.

<br>

## Playback tab

<img alt="UI render of the Playback tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-playback-render.png" width="760">

*UI render of the Playback tab: a design mockup, not an in-game screenshot. Names and videos are examples.*

| Setting | What it does |
|---|---|
| Quality | The resolution to play at, from what the video actually offers |
| **Loop** *(new)* | Replay from the start when the video ends. Off by default; locked while a live stream plays |

- **Player:** play / pause, the seek bar, volume and popout sit under the video.
- **Search:** paste a link or type to search, then click a card to play it straight away.
- **Popout:** plays the video in a separate window, as an in-game picture-in-picture overlay,
  fullscreen, or borderless (edge to edge), so you can watch away from the screen.

<br>

## Queue tab

Each display can line videos up to play one after another *(new)*.

<img alt="UI render of the Queue tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-queue-render.png" width="760">

*UI render of the Queue tab: a design mockup, not an in-game screenshot. Names and videos are examples.*

- **Add from the menu:** hover a search result or suggestion card and click the small **+**.
- **Add from chat:** `/display queue this add <url>`. The hint on this tab leaves out `this` in
  1.0.1, but the command needs it.
- **Remove or skip:** each entry has a remove button, and **Skip** (the arrow) plays the next one now.
- `/display queue this` also takes `remove <number>`, `skip`, `clear` and `list`.

A queue holds 25 videos by default. While **Loop** is on, the current video keeps repeating, so turn
Loop off or use Skip to move on.

<br>

## Access & sync tab

<img alt="UI render of the Access &amp; sync tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-access-render.png" width="760">

*UI render of the Access & sync tab: a design mockup, not an in-game screenshot. Names and videos are examples.*

### Playback mode

| Mode | What it does |
|---|---|
| Local | Each player controls their own copy |
| Synced | Everyone watching sees the same play / pause / position, kept in step by the server |
| Broadcast | A locked ambient mode for lobby screens; nobody can pause or seek it |

**Watch Party** shows here while one is running.

### Who can control a display

| Access | Who can change it |
|---|---|
| Everyone | Any player |
| Region members | Members of the WorldGuard region it stands in (shown when the server has WorldGuard) |
| Locked | Only the owner and server staff |
| **Server Staff** *(new)* | Only staff. Deliberately **excludes the owner**, so staff can take over a display; only staff can switch it back |

### Sync Groups *(new)*

Two displays that **touch, or sit one wall block apart** (back-to-back screens, for example) can be
linked so they always show the same thing.

```
/display link this <other display's name or id>
/display unlink this
```

- **Shared by both:** playback, seeking, video changes, the queue, the playback mode, Loop and Audio
  range. Linking sets both displays to **Synced**.
- **Your own settings:** your volume, quality and brightness also apply to both.
- **Kept separate:** each display's access rules.

The tab shows which display this one is linked with, and its **Remove sync** button unlinks them
(anyone allowed to link here can use it). Linking itself stays in chat, where the adjacency rule is
checked.

Give displays short names with `/display name this <name>` to make linking easier. A player can
hold 2 Sync Groups by default; staff have no limit. Pointing at the other display by name or id needs
the `novadisplay.remote` permission (operators by default).

<br>

## Advanced tab

<img alt="UI render of the Advanced tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-advanced-render.png" width="760">

*UI render of the Advanced tab: a design mockup, not an in-game screenshot. Names and videos are examples.*

| Setting | What it does |
|---|---|
| Brightness | How bright the screen is |
| **Powered** *(new)* | Turn the display off without losing its place. Locked during a watch party or broadcast |
| 3D audio | Off / On: plain stereo, or 3D sound that comes from the screen's direction, with walls muffling it and room echo |
| **Audio range** *(new)* | How far away the display can be heard, 8 to 128 blocks, or **Auto** for each player's own setting |

The sidebar jumps between them.

<br>

## Owner tab

<img alt="UI render of the Owner tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-owner-render.png" width="760">

*UI render of the Owner tab: a design mockup, not an in-game screenshot. Names and videos are examples.*

- **Report** flags the display to server staff. Any player can use it when the server has reporting
  turned on.
- **Unlink display** ends the Sync Group. It shows while the display is linked and does the same as
  **Remove sync**.
- **Delete display** removes it for good. It needs the display's owner or server staff.

<br>

## Coming soon tab

<img alt="UI render of the Coming soon tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-coming-soon-render.png" width="760">

*UI render of the Coming soon tab: a design mockup, not an in-game screenshot. Names and videos are examples.*

This tab lists features planned for a later release, each marked with a yellow **COMING SOON** badge.
They aren't in this version yet; the tab shows where each one will live.
