# Using displays

## Building a display

1. Build a flat wall from **black concrete** (slabs and stairs of it count too).
2. Hold a **diamond axe**: left-click one corner, right-click the opposite corner.
3. Look at it and run `/display create`.
4. **Sneak + right-click** the display to open its menu, then paste a link into the search box.

Server admins can change the block and the tool, so yours may differ. Sizes run from 1×1 up to
32×24 blocks by default.

## The display menu

Sneak + right-click a display. The menu has four tabs:

- **Playback**: the video preview (play / pause, seek bar, volume, popout), search and suggestions,
  the video and audio settings below, and an **Up next** row with Skip.
- **Access & sync**: Playback mode and Access.
- **Advanced**: the display's queue and its Sync Group (see below).
- **Moderation**: Report and Delete.

### Playback tab
The video preview with play / pause, seek bar, volume and popout, search and suggestions, the video
and audio settings, and the **Up next** row.

<img alt="UI render of the Playback tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-playback-render.png" width="760">

*UI render of the Playback tab: a design mockup, not an in-game screenshot. In game the menu uses
Minecraft's own panel and button art.*

<br>

### Settings

| Setting | What it does |
|---|---|
| Quality | The resolution to play at, from what the video actually offers |
| Brightness | How bright the screen is |
| 3D audio | Off / Enhanced / Advanced: flat stereo up to full binaural sound with walls muffling it and room reverb |
| Playback mode | **Local**: each player controls their own copy. **Synced**: everyone watching sees the same play / pause / position, kept in step by the server. **Broadcast**: a locked ambient mode for lobby screens; nobody can pause or seek it. **Watch Party** shows here while one is running |
| Access | Who may control the display: see below |
| **Loop** *(new)* | Replay from the start when the video ends. Off by default; locked while a live stream plays |
| **Powered** *(new)* | Turn the display off without losing its place. Locked during a watch party or broadcast |
| **Audio range** *(new)* | How far away the display can be heard, 8 to 128 blocks, or **Auto** for each player's own setting |

The **search box** in the tab strip filters the rows as you type and marks other tabs that match. Every row has a **↺** button that
resets it, and a tooltip when you hover it.

## The video queue *(new)*

Each display can line videos up to play one after another.

- In the menu, the small **+** on a search result or suggestion card adds it to the queue.
  Clicking the card itself still plays it straight away.
- `/display queue this add <url>` adds from chat; `remove`, `skip`, `clear` and `list` manage it.
- The menu's **Advanced** tab lists what's queued. Each entry has a remove button, and **Skip**
  plays the next one now. The Playback tab's **Up next** row has Skip too, and a button that opens
  the list.

### Advanced tab
The queue, with a remove button on each entry and **Skip**, and the Sync Group, with the linked
display and **Remove sync**.

<img alt="UI render of the Advanced tab with the queue and Sync Group" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-advanced-render.png" width="760">

*UI render of the Advanced tab: a design mockup, not an in-game screenshot.*

<br>

A queue holds 25 videos by default.

## Sync Groups *(new)*

Two displays that **touch, or sit one wall block apart** (back-to-back screens, for example) can be
linked so they always show the same thing: playback, seeking, video changes and the queue mirror
across both. Each display keeps its own audio range, loop setting and access rules.

```
/display link this <other display's name or id>
/display unlink this
```

The menu's **Advanced** tab shows which display this one is linked with, and its **Remove sync**
button unlinks them (anyone allowed to link here can use it). Linking itself stays in chat, where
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

Access and Playback mode live on the menu's **Access & sync** tab.

### Access & sync tab
Playback mode (Local, Synced or Broadcast) and Access (who may control the display).

<img alt="UI render of the Access &amp; sync tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-access-render.png" width="760">

*UI render of the Access & sync tab: a design mockup, not an in-game screenshot.*

<br>

## Reporting and deleting

The **Moderation** tab has **Report**, which any player can use to flag a display to server staff
(when the server has reporting turned on), and **Delete**, which needs the display's owner or
server staff.

### Moderation tab
**Report** flags the display to server staff, and **Delete** removes it.

<img alt="UI render of the Moderation tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-moderation-render.png" width="760">

*UI render of the Moderation tab: a design mockup, not an in-game screenshot.*

<br>

## Watching away from the screen

The popout button in the preview plays the video in a separate window, as an in-game
picture-in-picture overlay, fullscreen, or borderless (edge to edge). This works as in Dream
Displays; the original wiki's [Using displays](https://github.com/arnodoelinger/dreamdisplays/wiki/%C2%A72.-Using-displays) page
covers it in more depth.
