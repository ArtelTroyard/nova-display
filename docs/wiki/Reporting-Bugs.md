# Reporting bugs

Report Nova Display bugs on **GitHub**: **[open a bug report](https://github.com/ArtelTroyard/nova-display/issues/new?template=bug_report.md)**, or browse the
[issue tracker](https://github.com/ArtelTroyard/nova-display/issues) first to see whether it's already known.

Please don't report them on the original Dream Displays project (it's a separate project and
can't fix Nova Display), or only in CurseForge comments, where they're easy to miss.

The **Report** button in the display menu is something else: it tells a server's own staff about a
display, and only works if they [set it up](Server-Admins#player-reports). It doesn't reach us.

## What to include

- **Versions:** mod loader (Fabric, NeoForge, Forge, Paper or Folia), Minecraft version, and
  Nova Display version (shown in the mod list and at the bottom right of the display menu)
- **The client log:** `.minecraft/logs/latest.log` from the session where it happened
- **The server log** as well, if it involves commands, Sync Groups, the queue or the Admin screen
- **The video link**, if it's about playback (freezing, stutter, no sound)
- **What happened and what you expected**, and the steps to make it happen again if you know them

### Shader pack problems

These details help us work out how a pack handles displays, so we can try to fix it in a later version:

- **The shader pack:** its name, version and where you downloaded it
- **Its settings:** the preset you use, and anything you changed
- **What runs it:** your Iris, Oculus or OptiFine version, and your Sodium version if you have it
- **Your graphics card** and its driver version
- **What changes:** only the display or the whole world, and whether it stops after `/display off`
- **A video or screenshot**, if you already have one. If it shows flashing, say so above the link

> [!WARNING]
> Please don't bring flashing back just to test or record it. A description is enough.

## Before reporting

- Check [[Troubleshooting]], which lists the common problems.
- Make sure every player and the server run the **same Nova Display version**.
