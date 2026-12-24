# Quick start

Build a screen, put a video on it and share it with everyone nearby.

## Before you start

- Install Nova Display on your **client**. If you play on a server, the server needs it too. See
  [[Installation]] for the right file.
- You need **black concrete** and a **diamond axe**. Server admins can change both, so yours may
  differ.

## Build a display

1. Build a flat wall from **black concrete** (slabs and stairs of it count too).
2. Hold the **diamond axe**: left-click one corner, then right-click the opposite corner.
3. Look at the wall and run `/display create`.

Sizes run from 1×1 up to 32×24 blocks by default.

## Play a video

1. **Sneak + right-click** the display to open its menu.
2. Paste a link into the search box, or type to search.
3. Click a card to play it.

<img alt="UI render of the Playback tab" src="https://raw.githubusercontent.com/ArtelTroyard/nova-display/main/docs/wiki/images/menu-playback-render.png" width="760">

*UI render of the Playback tab: a design mockup, not an in-game screenshot. Names and videos are examples.*

## Add videos to the queue

1. In the menu, hover a card on the **Playback** tab.
2. Click the small **+** in the corner of its picture.
3. Open the **Queue** tab to see what plays next.

If **Loop** is on, the current video keeps repeating. Turn it off to move through the queue.

## Link two screens

Two displays that touch, or sit one wall block apart, can play in step as a Sync Group. Displays
that are further apart can't be linked, not even by staff.

1. Look at the second display and give it a short name: `/display name this Screen2`.
2. Look at the first display and run `/display link this Screen2`.

To separate them, run `/display unlink this`.

> [!NOTE]
> Linking by name needs the `novadisplay.remote` permission, which only operators have by default. If
> the command is refused, ask a staff member to link them or to give you that permission.

## Where to go next

- [[Using Displays]]: every tab and setting in the menu
- [[Commands and Permissions]]: every command
- [[Server Admins]]: the Admin screen, staff access and configuration
- [[Troubleshooting]]: fixes for common problems
