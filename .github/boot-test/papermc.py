# papermc.py <project> [version]: prints "<version> <download url>" for the newest build of a
# PaperMC project (paper, folia) from the Fill v3 API. With no version, picks the newest version
# that has a build. Dumps the API response and exits non-zero if the schema isn't what we expect.
import json, sys, urllib.request

API = "https://fill.papermc.io/v3/projects"
project = sys.argv[1]
wanted = sys.argv[2] if len(sys.argv) > 2 and sys.argv[2] else None


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "dreamdisplays-2.0-ci (github.com/ArtelTroyard/nova-display)"})
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r)


def key(v):
    return tuple(int(p) if p.isdigit() else -1 for p in v.replace("-", ".").split("."))


def latest_build(version):
    try:
        build = get(f"{API}/{project}/versions/{version}/builds/latest")
    except Exception:
        return None
    url = (build.get("downloads", {}).get("server:default") or {}).get("url")
    return url


meta = get(f"{API}/{project}")
groups = meta.get("versions")
if not isinstance(groups, dict):
    sys.exit(f"unexpected {project} metadata: {json.dumps(meta)[:2000]}")
versions = sorted({v for vs in groups.values() for v in vs if "pre" not in v and "rc" not in v}, key=key, reverse=True)
for v in ([wanted] if wanted else versions):
    url = latest_build(v)
    if url:
        print(v, url)
        sys.exit(0)
sys.exit(f"no {project} build found (wanted={wanted}); versions: {versions[:15]}")
