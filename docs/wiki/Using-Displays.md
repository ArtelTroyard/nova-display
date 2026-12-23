# Using displays

## Building a display

1. Build a flat wall from **black concrete** (slabs and stairs of it count too).
2. Hold a **diamond axe**: left-click one corner, right-click the opposite corner.
3. Look at it and run `/display create`.
4. **Sneak + right-click** the display to open its menu, then paste a link into the search box.

Server admins can change the block and the tool, so yours may differ. Sizes run from 1×1 up to
32×24 blocks by default.

## The display menu

Sneak + right-click a display. The menu has six tabs:

- **Playback**: the video preview (play / pause, seek bar, volume, popout) with
  Quality and Loop above it, then search and suggestions.
- **Queue**: the videos lined up to play next (see below).
- **Access & sync**: Playback mode, Access and the Sync Group.
- **Advanced**: Brightness, Powered, 3D audio and Audio range.
- **Owner**: Report, Unlink (while linked) and Delete.
- **Coming soon**: features planned for a later release. They aren't in this version yet.

### Playback tab
The video preview with play / pause, seek bar, volume and popout, Quality and Loop next to its
title, and search and suggestion cards.

<img alt="UI render of the Playback tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-playback-render.png" width="760">

*UI render of the Playback tab: a design mockup, not an in-game screenshot.*

<br>

### Settings

| Setting | What it does |
|---|---|
| Quality | The resolution to play at, from what the video actually offers |
| Brightness | How bright the screen is |
| 3D audio | Off / On: plain stereo, or 3D sound that comes from the screen's direction, with walls muffling it and room echo |
| Playback mode | **Local**: each player controls their own copy. **Synced**: everyone watching sees the same play / pause / position, kept in step by the server. **Broadcast**: a locked ambient mode for lobby screens; nobody can pause or seek it. **Watch Party** shows here while one is running |
| Access | Who may control the display: see below |
| **Loop** *(new)* | Replay from the start when the video ends. Off by default; locked while a live stream plays |
| **Powered** *(new)* | Turn the display off without losing its place. Locked during a watch party or broadcast |
| **Audio range** *(new)* | How far away the display can be heard, 8 to 128 blocks, or **Auto** for each player's own setting |

The **search box** at the end of the tab row filters the rows as you type and marks other tabs that
match. Every setting has a **↺** button that resets it.

### Advanced tab
Brightness, Powered, 3D audio and Audio range, with a sidebar to jump between them.

<img alt="UI render of the Advanced tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-advanced-render.png" width="760">

*UI render of the Advanced tab: a design mockup, not an in-game screenshot.*

<br>

## The video queue *(new)*

Each display can line videos up to play one after another.

- In the menu, the small **+** on a search result or suggestion card adds it to the queue.
  Clicking the card itself still plays it straight away.
- `/display queue this add <url>` adds from chat; `remove`, `skip`, `clear` and `list` manage it.
- The menu's **Queue** tab lists what's queued. Each entry has a remove button, and **Skip**
  plays the next one now.

### Queue tab

<img alt="UI render of the Queue tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-queue-render.png" width="760">

*UI render of the Queue tab: a design mockup, not an in-game screenshot.*

<br>

A queue holds 25 videos by default.

## Sync Groups *(new)*

Two displays that **touch, or sit one wall block apart** (back-to-back screens, for example) can be
linked so they always show the same thing: playback, seeking, video changes and the queue mirror
across both. Linking sets both displays to **Synced**, and they share the playback mode, Loop and
Audio range. Your own volume, quality and brightness also apply to both. Each display keeps its own
access rules.

```
/display link this <other display's name or id>
/display unlink this
```

The menu's **Access & sync** tab shows which display this one is linked with, and its **Remove sync**
button unlinks them (anyone allowed to link here can use it). The **Owner** tab has the same button,
called **Unlink display**. Linking itself stays in chat, where
the adjacency rule is checked.

Give displays short names with `/display name this <name>` to make linking easier. A player can
hold 2 Sync Groups by default; staff have no limit.

## Who can control a display

| Access | Who can change it |
|---|---|
| Everyone | Any player |
| Region members | Members of the WorldGuard region it stands in |
| Locked | Only the owner and server staff |
| **Server Staff** *(new)* | Only staff. Deliberately **excludes the owner**, so staff can take over a display; only staff can switch it back |

Access, Playback mode and the Sync Group live on the menu's **Access & sync** tab.

### Access & sync tab
Playback mode (Local, Synced or Broadcast), Access (who may control the display) and the Sync
Group, with the linked display and **Remove sync**.

<img alt="UI render of the Access &amp; sync tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-access-render.png" width="760">

*UI render of the Access & sync tab: a design mockup, not an in-game screenshot.*

<br>

## Reporting and deleting

The **Owner** tab has **Report**, which any player can use to flag a display to server staff
(when the server has reporting turned on), and **Delete**, which needs the display's owner or
server staff.

### Owner tab
**Report** flags the display to server staff, **Unlink** shows while the display is linked, and
**Delete** removes it.

<img alt="UI render of the Owner tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-owner-render.png" width="760">

*UI render of the Owner tab: a design mockup, not an in-game screenshot.*

<br>

## Coming soon

The **Coming soon** tab lists features planned for a later release, each marked with a yellow
**COMING SOON** badge. They aren't in this version yet; the tab shows where each one will live.

<img alt="UI render of the Coming soon tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-coming-soon-render.png" width="760">

*UI render of the Coming soon tab: a design mockup, not an in-game screenshot.*

<br>

## Watching away from the screen

The popout button in the preview plays the video in a separate window, as an in-game
picture-in-picture overlay, fullscreen, or borderless (edge to edge).
