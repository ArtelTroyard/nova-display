# CurseForge description

The CurseForge project page uses the description editor's **Markdown** mode, and its text is kept in step with
`README.md` by hand. After a README change, copy the changed sections across with these adjustments:

- leave out the banner (CurseForge shows the first gallery image as the header) and the link back to CurseForge
- drop HTML comments, and turn the centered `<div><img></div>` images into Markdown images
- make relative links and `#section` links absolute GitHub URLs

Avoid `<`, `>` and `&` inside README table cells: the CurseForge editor escapes them again on every save
(`>=` turned into `&amp;amp;gt;=` on the live page), so write them out in words instead.

`curseforge-description.html` is an HTML rendering of the README made by `python3 docs/make-curseforge-description.py`
(needs the `markdown` package). Use it as a reference or for an editor in HTML mode.
