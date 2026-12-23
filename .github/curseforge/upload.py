"""Uploads a release's mod jars to CurseForge, one file per loader and Minecraft version.

    python3 upload.py <folder with the jars> <version> <changelog.md> [--only TEXT] [--publish]

Without --publish it only looks up CurseForge's version ids and prints what it would upload.
Needs CURSEFORGE_TOKEN and CURSEFORGE_PROJECT_ID in the environment.

Paper, Velocity and BungeeCord jars are skipped: they aren't mods, and a CurseForge project of the
Mods class has no loader to file them under.
"""
import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid
from dataclasses import dataclass
from pathlib import Path

API = os.environ.get("CURSEFORGE_API", "https://minecraft.curseforge.com/api")
LOADERS = {"fabric": "Fabric", "neoforge": "NeoForge", "forge": "Forge"}
# CurseForge project slug, project id and relation, the same ones release.yml declares.
RELATIONS = {
    "fabric": [("fabric-api", 306612, "requiredDependency"), ("modmenu", 308702, "optionalDependency")],
    "neoforge": [],
    "forge": [],
}
SHARED_RELATIONS = [("luckperms", 431733, "optionalDependency"), ("cloth-config", 348521, "optionalDependency")]


@dataclass(frozen=True)
class ModFile:
    path: Path
    loader: str
    minecraft: str
    java: str


def call(path: str, token: str, body: bytes | None = None, content_type: str | None = None):
    headers = {"X-Api-Token": token, "User-Agent": "nova-display-release", "Accept": "application/json"}
    if content_type:
        headers["Content-Type"] = content_type
    request = urllib.request.Request(API + path, data=body, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=300) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        detail = error.read().decode("utf-8", "replace")[:1000]
        sys.exit(f"::error::CurseForge answered {error.code} for {path}: {detail}")


def find_files(folder: Path, version: str, versions: dict[str, dict[str, str]]) -> list[ModFile]:
    """Every loader jar of [version]. The main target goes last, so it tops CurseForge's file list."""
    files = []
    for path in folder.glob("*.jar"):
        match = re.fullmatch(rf"novadisplay-(fabric|neoforge|forge)-(.+)-{re.escape(version)}\.jar", path.name)
        if not match:
            print(f"Skipping {path.name}: not a mod jar of {version}")
            continue
        loader, minecraft = match.groups()
        if minecraft not in versions:
            sys.exit(f"::error::{path.name} is for {minecraft}, which versions.json doesn't list")
        files.append(ModFile(path, loader, minecraft, versions[minecraft]["java.version"]))
    missing = [mc for mc in versions if not any(f.loader == "fabric" and f.minecraft == mc for f in files)]
    if missing:
        sys.exit(f"::error::No Fabric jar for {', '.join(missing)}")
    order = list(versions)
    return sorted(files, key=lambda f: (f.minecraft == "26.3", order.index(f.minecraft), f.loader == "fabric"))


class VersionIds:
    """CurseForge's numeric ids. The same name can exist under several types (Bukkit has its own
    "1.20.1"), so every lookup is limited to the types that belong to mods."""

    def __init__(self, token: str) -> None:
        self._types = {t["id"]: t["slug"] for t in call("/game/version-types", token)}
        self._versions = call("/game/versions", token)

    def find(self, name: str, slug_pattern: str) -> int:
        ids = [
            v["id"]
            for v in self._versions
            if v["name"] == name and re.fullmatch(slug_pattern, self._types.get(v["gameVersionTypeID"], ""))
        ]
        if len(ids) != 1:
            sys.exit(f"::error::Expected one CurseForge entry for {name} ({slug_pattern}), found {len(ids)}")
        return ids[0]

    def for_file(self, file: ModFile) -> list[int]:
        return [
            self.find(file.minecraft, r"minecraft-[\d-]+"),
            self.find(LOADERS[file.loader], "modloader"),
            self.find(f"Java {file.java}", "java"),
            self.find("Client", "environment"),
            self.find("Server", "environment"),
        ]


def upload(file: ModFile, metadata: dict, project: str, token: str) -> int:
    boundary = uuid.uuid4().hex
    head = (
        f'--{boundary}\r\nContent-Disposition: form-data; name="metadata"\r\n\r\n{json.dumps(metadata)}\r\n'
        f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{file.path.name}"\r\n'
        "Content-Type: application/java-archive\r\n\r\n"
    ).encode()
    body = head + file.path.read_bytes() + f"\r\n--{boundary}--\r\n".encode()
    return call(f"/projects/{project}/upload-file", token, body, f"multipart/form-data; boundary={boundary}")["id"]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("folder", type=Path)
    parser.add_argument("version")
    parser.add_argument("changelog", type=Path)
    parser.add_argument("--only", default="", help="upload only files whose name contains this text")
    parser.add_argument("--publish", action="store_true")
    args = parser.parse_args()

    token = os.environ.get("CURSEFORGE_TOKEN", "")
    project = os.environ.get("CURSEFORGE_PROJECT_ID", "")
    if not token or not project:
        sys.exit("::error::CURSEFORGE_TOKEN and CURSEFORGE_PROJECT_ID must be set")
    if not project.isdigit():
        sys.exit("::error::CURSEFORGE_PROJECT_ID must be Nova Display's own numeric project id")
    changelog = args.changelog.read_text(encoding="utf-8").strip()
    if not changelog:
        sys.exit("::error::The changelog is empty; CurseForge requires one")

    versions = json.loads(Path("versions.json").read_text(encoding="utf-8"))["versions"]
    files = [f for f in find_files(args.folder, args.version, versions) if args.only in f.path.name]
    if not files:
        sys.exit(f"::error::No mod jar matches '{args.only}'")
    ids = VersionIds(token)
    # Every id is looked up before the first upload, so a missing one can't leave a half-finished release.
    plan = [(file, ids.for_file(file)) for file in files]

    for number, (file, game_versions) in enumerate(plan, 1):
        name = f"Nova Display {args.version} - {LOADERS[file.loader]} {file.minecraft}"
        print(f"[{number}/{len(plan)}] {name}: {file.path.name}, Java {file.java}, Client + Server, ids {game_versions}")
        if not args.publish:
            continue
        metadata = {
            "changelog": changelog,
            "changelogType": "markdown",
            "displayName": name,
            "gameVersions": game_versions,
            "releaseType": "release",
            "relations": {
                "projects": [
                    {"slug": slug, "projectID": project_id, "type": kind}
                    for slug, project_id, kind in RELATIONS[file.loader] + SHARED_RELATIONS
                ]
            },
        }
        print(f"    uploaded as file {upload(file, metadata, project, token)}", flush=True)
    print("Done." if args.publish else "Dry run: nothing was uploaded.")


if __name__ == "__main__":
    main()
