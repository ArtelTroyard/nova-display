# Wiki: quick start page and renders that match 1.0.1

Status: built from the outline; Artel Troyard reviews it in the pull request.

## Why

Players should find out how to use the mod quickly. The wiki's tone is mostly fine, but the steps sit
among reference details, and the menu renders no longer match the 1.0.1 menu.

- **Goals:** a first display in a minute; every setting easy to look up; renders that match 1.0.1.
- **Not goals:** new branding, changes to the mod's menu, a rewrite of pages that already work.
- **Avoid:** chatty filler, blunt one-word answers, or losing details the wiki has today.

## Approaches

1. **Split (chosen).** A new Quick Start page, with Using Displays kept as the reference. One more page.
2. **Tidy the current pages.** Less work, but Using Displays stays the only, long, how-to page.
3. **Rewrite every page.** The most even voice, but it risks new mistakes on pages that read well.

Artel Troyard chose 1, and also likes parts of the current setup. So the page order, tables, notes,
image style and tone stay unless the split needs a change.

## Pages

- **Quick Start (new, after Installation in the sidebar and on Home).** Before you start; build a
  display; play a video; add videos to the queue; link two screens; where to go next. Numbered steps,
  one line each, with the Playback render.
- **Using Displays (same name and links).** The menu tab by tab, in the menu's own order: Playback,
  Queue, Access & sync, Advanced, Owner, Coming soon. Each tab has its render once, then its settings.
  Sync Groups, access levels and the popout keep their full details. The building steps move to
  Quick Start, with a link, and the size limits and "yours may differ" note go with them.
- **Troubleshooting.** Same headings. Each answer starts with the fix, then the reason, then the
  issue link and version history.
- **Home.** One new row for Quick Start.
- **Server Admins.** Admin render and its caption only.
- **Commands and Permissions, Roadmap.** No changes.

After the first review, on the preview:

- **Region members and WorldGuard** are explained on Using Displays and Server Admins: WorldGuard is a
  separate, optional Paper plugin. Installation, Troubleshooting and the README match.
- **Report** is described as what it is: off by default, and only a message to the server's own Discord
  channel. Server Admins has the setup steps.
- **1.0.1:** Home, Using Displays and Troubleshooting name the version, the "(new)" tags are gone, and
  problems that 1.0.1 fixed moved into one short table.
- **Credits** includes the AI disclosure from the README.

## Wording rules

- Start with what to do. Add one sentence of "why" only where it helps.
- Full, polite sentences in plain words. Contractions are fine; jokes and sales talk are not.
- Version history goes last in an answer, never first.

## Renders

Redraw all seven to match the 1.0.1 menu: Playback, Queue, Access & sync, Advanced, Owner, Coming
soon and Admin. They stay renders with invented names, videos and coordinates, and keep the
"design mockup" caption. The live test screenshots are a private reference and are not published.

- Playback: Quality and Loop above the video, grey stone buttons and seek bar, thumbnail cards.
- Access & sync: Everyone, Server Staff and Locked, as on a server without WorldGuard.
- Advanced: 3D audio is Off / On.
- Owner: Report, Unlink and Delete.
- Admin: name, owner and Sync Group on the first line; place, playback mode and video on the second.
- The version label reads "1.0.1", without "Alpha".

File names stay the same, so the README picks the new images up. `menu-moderation-render.png` is a
copy of the Owner render kept for older links, and is replaced too. Playback is redrawn again when
1.0.2 changes its controls ([#158](https://github.com/ArtelTroyard/nova-display/issues/158)).

## Checks

- Every setting, limit and command on the old Using Displays page is still in the wiki.
- Labels in the renders match `en_us.json` and the menu code.
- All wiki links and image links resolve.

## Left to the builder

How the renders are drawn, exact wording, and the example names and videos in the renders.
