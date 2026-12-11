# Using displays

## Building a display

1. Build a flat wall from **black concrete** (slabs and stairs of it count too).
2. Hold a **diamond axe**: left-click one corner, right-click the opposite corner.
3. Look at it and run `/display create`.
4. **Sneak + right-click** the display to open its menu, then paste a link into the search box.

Server admins can change the block and the tool, so yours may differ. Sizes run from 1×1 up to
32×24 blocks by default.

## The display menu

Sneak + right-click a display. The menu has three parts: the **video preview** (play / pause,
seek bar, volume, popout), the **settings panel**, and the **search / suggestions** panel.

<img alt="The Nova Display settings panel (composed from the mod's UI sprites)" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/settings.png" width="430">

| Setting | What it does |
|---|---|
| Quality | The resolution to play at, from what the video actually offers |
| Brightness | How bright the screen is |
| 3D audio | Off / Enhanced / Advanced: flat stereo up to full binaural sound with walls muffling it and room reverb |
| Playback mode | **Local**: each player controls their own copy. **Synced**: everyone watching sees the same play / pause / position, kept in step by the server. **Broadcast**: a locked ambient mode for lobby screens; nobody can pause or seek it. **Watch Party** shows here while one is running |
| Access | Who may control the display: see below |
| **Loop** *(new)* | Replay from the start when the video ends. Off by default; locked while a live stream plays |
| **Powered** *(new)* | Turn the display off without losing its place. Locked during a watch party or broadcast |
| **Audio range** *(new)* | How far away the display can be heard, 8–128 blocks, or **Auto** for each player's own setting |

The **search box** at the top filters the rows as you type. Every row has a **↺** button that
resets it, and a tooltip when you hover it.

## The video queue *(new)*

Each display can line videos up to play one after another.

- In the menu, the small **+** on a search result or suggestion card adds it to the queue.
  Clicking the card itself still plays it straight away.
- `/display queue this add <url>` adds from chat; `remove`, `skip`, `clear` and `list` manage it.

A queue holds 25 videos by default.

## Sync Groups *(new)*

Two displays that **touch, or sit one wall block apart** (back-to-back screens, for example) can be
linked so they always show the same thing: playback, seeking, video changes and the queue mirror
across both. Each display keeps its own audio range, loop setting and access rules.

```
/display link this <other display's name or id>
/display unlink this
```

Give displays short names with `/display name this <name>` to make linking easier. A player can
hold 2 Sync Groups by default; staff have no limit.

## Who can control a display

| Access | Who can change it |
|---|---|
| Everyone | Any player |
| Region members | Members of the WorldGuard region it stands in |
| Locked | Only the owner and server staff |
| **Server Staff** *(new)* | Only staff. Deliberately **excludes the owner**, so staff can take over a display; only staff can switch it back |

## Watching away from the screen

The popout button in the preview plays the video in a separate window, as an in-game
picture-in-picture overlay, or fullscreen. This works as in Dream Displays; the original wiki's
[Using displays](https://github.com/arnodoelinger/dreamdisplays/wiki/%C2%A72.-Using-displays) page
covers it in more depth.
