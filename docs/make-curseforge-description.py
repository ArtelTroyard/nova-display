"""Regenerates docs/curseforge-description.html from README.md for the CurseForge page.

CurseForge already shows the first gallery image (the banner) as the page header, so the README's
banner is dropped here, along with the link back to CurseForge itself. HTML comments are removed.

    python3 docs/make-curseforge-description.py
"""
import pathlib
import re

import markdown

root = pathlib.Path(__file__).resolve().parent.parent
readme = (root / "README.md").read_text()
readme = re.sub(r"<!--.*?-->", "", readme, flags=re.S)
# The banner block: the first <div> holding the nova-display-banner image.
readme = re.sub(r'<div align="center">\s*<a [^>]*><img [^>]*nova-display-banner[^>]*></a>\s*</div>\s*', "", readme, count=1)
# The link to this same CurseForge page.
readme = re.sub(r'<a href="https://www\.curseforge\.com/minecraft/mc-mods/nova-display"><img [^>]*></a>\s*', "", readme)
html = markdown.markdown(readme, extensions=["tables", "fenced_code", "md_in_html"]).replace("\\|", "|")
html = re.sub(r">\s*\n\s*<", "><", html)
(root / "docs" / "curseforge-description.html").write_text(html)
print(f"wrote {len(html)} characters")
