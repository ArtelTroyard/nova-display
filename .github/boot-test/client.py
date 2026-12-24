# client.py <fabric|neoforge|forge> <mc> <nova display jar>
#
# Starts the real game client with Nova Display on a virtual screen, joins the server that is
# running on localhost:25565, stays in the world for a while, and fails if the client crashed,
# logged a mixin failure or an error from our code, never finished the Nova Display handshake, or
# never showed the video on the display.
#
# It is a minimal launcher: Mojang's version files plus each loader's own installer or profile,
# with an offline player name. Files go to ./client, the log to boot-client-<loader>.log and a
# screenshot to client.jpg.
#
# STEPS (environment, optional) drives the client after the video shows, to look at the menus: steps
# separated by ";", see run_steps below. Every "shot <name>" is saved to shots/<name>.jpg.
#
# NOVA_AUDIO=true (environment, optional) keeps the display alone between its two speakers, for the "sound"
# step (see nova-audio.py).
#
# SHADER_PACK=<Modrinth project>:<version>[:<option>=<value>,...] (environment, optional) adds Sodium, Iris and
# that shader pack to a Fabric client, to see how displays look with it.
#
# DIRECT_JOIN=true (environment, optional) makes versions before 1.20 join with the launcher's --server
# option instead of clicking through the server list.
import concurrent.futures, glob, json, os, re, shutil, struct, subprocess, sys, time, urllib.request, zipfile

loader, mc, jar = sys.argv[1:4]
ROOT = os.path.abspath("client")
LOG = os.path.abspath(f"boot-client-{loader}.log")
SERVER_LOG = os.path.abspath("server/logs/latest.log")
PLAYER = "BootTester"
IN_WORLD_SECONDS = 60
with open("versions.json") as f:
    props = json.load(f)["versions"][mc]


def get(url, path=None):
    for attempt in range(4):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "nova-display-ci (github.com/ArtelTroyard/nova-display)"})
            with urllib.request.urlopen(req, timeout=60) as r:
                data = r.read()
            break
        except Exception:
            if attempt == 3:
                raise
            time.sleep(3)
    if path is None:
        return data
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(data)


def allowed(rules):
    ok = not rules
    for rule in rules or []:
        if "features" in rule:
            continue
        os_rule = rule.get("os", {})
        if os_rule.get("name", "linux") == "linux" and os_rule.get("arch", "x86_64") in ("x86_64", "amd64") and "version" not in os_rule:
            ok = rule["action"] == "allow"
    return ok


def maven_path(name):
    name, _, ext = name.partition("@")
    group, artifact, version, *classifier = name.split(":")
    file = "-".join([artifact, version, *classifier]) + "." + (ext or "jar")
    return f"{group.replace('.', '/')}/{artifact}/{version}/{file}"


# Vanilla
manifest = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
vanilla = json.loads(get(next(v["url"] for v in manifest["versions"] if v["id"] == mc)))
os.makedirs(f"{ROOT}/versions/{mc}", exist_ok=True)
with open(f"{ROOT}/versions/{mc}/{mc}.json", "w") as f:
    json.dump(vanilla, f)
get(vanilla["downloads"]["client"]["url"], f"{ROOT}/versions/{mc}/{mc}.jar")
index = vanilla["assetIndex"]
get(index["url"], f"{ROOT}/assets/indexes/{index['id']}.json")
with open(f"{ROOT}/assets/indexes/{index['id']}.json") as f:
    hashes = {o["hash"] for o in json.load(f)["objects"].values()}
with concurrent.futures.ThreadPoolExecutor(32) as pool:
    list(pool.map(lambda h: get(f"https://resources.download.minecraft.net/{h[:2]}/{h}", f"{ROOT}/assets/objects/{h[:2]}/{h}"), hashes))
print(f"vanilla {mc}: {len(hashes)} assets")

# Loader
if loader == "fabric":
    profile = json.loads(get(f"https://meta.fabricmc.net/v2/versions/loader/{mc}/{props['fabric.loader.version']}/profile/json"))
    shutil.copytree("server/mods", f"{ROOT}/mods")
else:
    with open(f"{ROOT}/launcher_profiles.json", "w") as f:
        f.write('{"profiles":{}}')
    subprocess.run(["java", "-jar", os.path.abspath("installer.jar"), "--installClient", ROOT], check=True, cwd=ROOT)
    found = [p for p in glob.glob(f"{ROOT}/versions/*/*.json") if os.path.basename(p) != f"{mc}.json"]
    with open(found[0]) as f:
        profile = json.load(f)
    os.makedirs(f"{ROOT}/mods")
for old in glob.glob(f"{ROOT}/mods/novadisplay-*.jar"):
    os.remove(old)
shutil.copy(jar, f"{ROOT}/mods/")
if "LIVEJAR" in os.environ.get("STEPS", ""):  # TEMPORARY
    os.remove(f"{ROOT}/mods/{os.path.basename(jar)}")
    here = os.path.dirname(os.path.abspath(__file__))
    get("https://github.com/ArtelTroyard/nova-display/releases/download/1.0.1/novadisplay-fabric-26.3-1.0.1.jar", f"{ROOT}/released.jar")
    with zipfile.ZipFile(f"{ROOT}/released.jar") as a, zipfile.ZipFile(f"{ROOT}/mods/novadisplay-fabric-26.3-1.0.1+shaderfix.1.jar", "w") as b:
        for i in a.infolist():
            d = a.read(i)
            if i.filename.endswith("render/texture/YuvConversionPass.class"):
                d = open(f"{here}/live.class", "rb").read()
            elif i.filename in ("fabric.mod.json", "assets/dreamdisplays/version.txt"):
                d = d.replace(b"1.0.1", b"1.0.1+shaderfix.1", 1)
            b.writestr(i, d)


def modrinth(project, folder, version="", **filters):
    """Downloads the newest file of a Modrinth project that fits the filters and whose version contains the given text."""
    query = "&".join(f"{k}=%5B%22{v}%22%5D" for k, v in filters.items())
    found = json.loads(get(f"https://api.modrinth.com/v2/project/{project}/version?{query}"))
    match = next((v for v in found if version in v["version_number"]), None)
    if match is None:
        raise SystemExit(f"{project} {version} is not on Modrinth; it has {[v['version_number'] for v in found][:20]}")
    file = next((f for f in match["files"] if f["primary"]), match["files"][0])
    get(file["url"], f"{ROOT}/{folder}/{file['filename']}")
    print(f"{project}: {file['filename']}")
    return file["filename"]


def shrink_photon_sky_light(path):
    """Halves the samples of Photon's sky light: the full 256 need more shared memory than software OpenGL has."""
    with zipfile.ZipFile(path) as z:
        files = [(i, z.read(i)) for i in z.infolist()]
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as z:
        for info, data in files:
            if info.filename.endswith("d4a_generate_sky_sh.csh"):
                data = data.replace(b"256", b"128").replace(b"    PARALLEL_REDUCTION_ITER(128u)\n", b"")
            z.writestr(info, data)


SHADER_PACK = os.environ.get("SHADER_PACK", "")
if SHADER_PACK and loader == "fabric":
    for mod in ("sodium", "iris"):
        modrinth(mod, "mods", loaders="fabric", game_versions=mc)
    project, version, options = (SHADER_PACK.split(":", 2) + ["", ""])[:3]
    pack = modrinth(project, "shaderpacks", version)
    shrink_photon_sky_light(f"{ROOT}/shaderpacks/{pack}")
    with open(f"{ROOT}/shaderpacks/{pack}.txt", "w") as f:
        f.write(options.replace(",", "\n") + "\n")
    os.makedirs(f"{ROOT}/config", exist_ok=True)
    with open(f"{ROOT}/config/iris.properties", "w") as f:
        f.write(f"enableShaders=true\nshaderPack={pack}\n")
if loader == "fabric" and mc == "26.3":  # TEMPORARY: FFmpeg from the dated release, "latest" is gone
    for kind, wanted, folder in (("gpl", "*/bin/ffmpeg", "ffmpeg/linux-x64-9.1"), ("lgpl-shared", "*/lib/*.so*", "native/linux-x64")):
        name = f"ffmpeg-n9.1-7-gb19b76de55-linux64-{kind}-9.1.tar.xz"
        get(f"https://github.com/BtbN/FFmpeg-Builds/releases/download/autobuild-2026-11-30-12-45/{name}", f"{ROOT}/{name}")
        os.makedirs(f"{ROOT}/novadisplay/{folder}", exist_ok=True)
        subprocess.run(["tar", "-xJf", f"{ROOT}/{name}", "-C", f"{ROOT}/novadisplay/{folder}", "--strip-components=2", "--wildcards", wanted], check=True)
        print(folder, os.listdir(f"{ROOT}/novadisplay/{folder}")[:12])
print("mods:", os.listdir(f"{ROOT}/mods"))
version_id = profile["id"]
os.makedirs(f"{ROOT}/versions/{version_id}", exist_ok=True)
version_jar = f"{ROOT}/versions/{version_id}/{version_id}.jar"
if not os.path.exists(version_jar):
    shutil.copy(f"{ROOT}/versions/{mc}/{mc}.jar", version_jar)

# Libraries: the loader's own versions win over vanilla's
natives = f"{ROOT}/natives"
os.makedirs(natives, exist_ok=True)
classpath, seen = [], set()
for lib in profile["libraries"] + vanilla["libraries"]:
    if not allowed(lib.get("rules")):
        continue
    parts = lib["name"].split("@")[0].split(":")
    downloads = lib.get("downloads", {})
    classifier = lib.get("natives", {}).get("linux")
    if classifier:
        native = downloads["classifiers"][classifier]
        path = f"{ROOT}/libraries/{native['path']}"
        get(native["url"], path)
        with zipfile.ZipFile(path) as z:
            for n in z.namelist():
                if n.endswith(".so"):
                    with open(f"{natives}/{os.path.basename(n)}", "wb") as f:
                        f.write(z.read(n))
    if classifier and "artifact" not in downloads:
        continue
    key = (parts[0], parts[1], *parts[3:])
    if key in seen:
        continue
    seen.add(key)
    artifact = downloads.get("artifact")
    rel = artifact["path"] if artifact else maven_path(lib["name"])
    path = f"{ROOT}/libraries/{rel}"
    if not os.path.exists(path):
        url = artifact["url"] if artifact else lib.get("url", "https://libraries.minecraft.net/").rstrip("/") + "/" + rel
        get(url, path)
    classpath.append(path)
classpath.append(version_jar)

values = {
    "auth_player_name": PLAYER, "version_name": version_id, "game_directory": ROOT, "assets_root": f"{ROOT}/assets",
    "assets_index_name": index["id"], "auth_uuid": "0" * 32, "auth_access_token": "0", "clientid": "0", "auth_xuid": "0",
    "user_type": "legacy", "version_type": "release", "natives_directory": natives, "launcher_name": "boot-test",
    "launcher_version": "1", "classpath": ":".join(classpath), "library_directory": f"{ROOT}/libraries",
    "classpath_separator": ":",
}


def arguments(kind):
    out = []
    for source in (vanilla, profile):
        for arg in source.get("arguments", {}).get(kind, []):
            if isinstance(arg, str):
                out.append(arg)
            elif not any("features" in r for r in arg["rules"]) and allowed(arg["rules"]):
                out += [arg["value"]] if isinstance(arg["value"], str) else arg["value"]
    return [re.sub(r"\$\{(\w+)\}", lambda m: values[m.group(1)], a) for a in out]


def join_from_server_list():
    """Joins like a player does, for versions without quick play: Multiplayer, then the only server."""
    def click(x, y, times=1):
        subprocess.run(["xdotool", "mousemove", str(x), str(y), "sleep", "0.3", "click", "--repeat", str(times),
                        "--delay", "80", "1"], check=False)
        time.sleep(3)

    # GUI scale 2 on a 1280x720 window. The clicks do nothing until the title screen is up.
    click(640, 344)
    click(640, 104, times=2)


def nbt_string(value):
    return struct.pack(">H", len(value)) + value.encode()


# --server exists before 1.20, but it connects while the game is still loading, which vanilla 1.18.2 can crash on.
quick_play = tuple(int(p) for p in mc.split(".")) >= (1, 20)
join = ["--quickPlayMultiplayer", "localhost:25565"] if quick_play else []
from_list = not quick_play and os.environ.get("DIRECT_JOIN") != "true"
if not quick_play and not from_list:
    join = ["--server", "localhost", "--port", "25565"]
if from_list:
    entry = b"".join(b"\x08" + nbt_string(k) + nbt_string(v) for k, v in (("ip", "localhost:25565"), ("name", "Boot test")))
    with open(f"{ROOT}/servers.dat", "wb") as f:
        f.write(b"\x0a" + nbt_string("") + b"\x09" + nbt_string("servers") + b"\x0a" + struct.pack(">i", 1) + entry + b"\x00\x00")
# Debug lines (Fabric, then NeoForge and Forge) are only printed when a check fails.
command = ["java", "-Xmx3G", "-Dfabric.log.level=debug", "-Dforge.logging.console.level=debug", *arguments("jvm"), profile["mainClass"], *arguments("game"), *join, "--width", "1280", "--height", "720"]
with open(f"{ROOT}/options.txt", "w") as f:
    f.write("onboardAccessibility:false\nskipMultiplayerWarning:true\npauseOnLostFocus:false\ntutorialStep:none\n"
            "guiScale:2\nrenderDistance:4\nsimulationDistance:5\nmaxFps:30\nsoundCategory_master:0.0\n")


def read(path):
    try:
        with open(path, errors="replace") as f:
            return f.read()
    except FileNotFoundError:
        return ""


def console(line):
    with open("server/console", "w") as f:
        f.write(line + "\n")


def screenshot():
    subprocess.run(["import", "-window", "root", "-resize", "960x", "-quality", "60", "client.jpg"], check=False)


def run_steps(steps):
    """Plays a list of input steps on the client: a small script for looking at a menu."""
    def xdo(*args):
        subprocess.run(["xdotool", *map(str, args)], check=False)
        time.sleep(0.4)

    os.makedirs("shots", exist_ok=True)
    for step in filter(None, (s.strip() for s in steps.split(";"))):
        action, _, rest = step.partition(" ")
        args = rest.split()
        print("step:", step)
        if action == "shot":  # shot <name>
            name = re.sub(r"[^\w-]", "", rest) or "shot"
            subprocess.run(["import", "-window", "root", "-quality", "70", f"shots/{name}.jpg"], check=False)
        elif action == "flicker":  # flicker <name>: prints the average color of the sky, the display and the ground over 24 frames
            for n in range(24):
                subprocess.run(["import", "-window", "root", "-quality", "70", "flicker.jpg"], check=False)
                colors = [subprocess.run(["convert", "flicker.jpg", "-crop", crop, "-scale", "1x1!", "-format",
                                          "%[fx:int(255*r)] %[fx:int(255*g)] %[fx:int(255*b)]", "info:"],
                                         capture_output=True, text=True, check=False).stdout
                          for crop in ("1280x200+0+0", "400x200+0+500", "400x150+840+560")]
                print(f"flicker {rest} {n}: sky {colors[0]} | display {colors[1]} | ground {colors[2]}")
                if n in (6, 7, 8):
                    shutil.copy("flicker.jpg", f"shots/{rest}-{n}.jpg")
                time.sleep(0.3)
        elif action == "wait":  # wait <seconds>
            time.sleep(min(float(rest), 60))
        elif action == "move":  # move <x> <y>, in window pixels
            # Two moves, so the game sees motion even when the pointer is already there.
            xdo("mousemove", int(args[0]) + 1, args[1])
            xdo("mousemove", *args)
        elif action == "click":  # click [x y]
            if args:
                xdo("mousemove", *args)
            xdo("click", 1)
        elif action == "use":  # sneak and right-click, which opens the menu of the display in view
            xdo("keydown", "shift")
            xdo("click", 3)
            xdo("keyup", "shift")
        elif action == "rightclick":
            xdo("click", 3)
        elif action == "sound":  # sound <name>: prints how loud each tone of the test video is in each ear
            subprocess.run([sys.executable, ".github/boot-test/sound.py", rest], check=False)
        elif action == "drag":  # drag <x1> <y1> <x2> <y2>
            xdo("mousemove", *args[:2])
            xdo("mousedown", 1)
            xdo("mousemove", *args[2:4])
            xdo("mouseup", 1)
        elif action == "scroll":  # scroll <up|down> <notches>
            xdo("click", "--repeat", args[1], "--delay", 60, 4 if args[0] == "up" else 5)
        elif action == "key":  # key <xdotool key name>
            xdo("key", rest)
        elif action == "type":  # type <text>, where {+40} becomes the time 40 seconds from now (HH:MM:SS)
            at = lambda m: time.strftime("%H:%M:%S", time.localtime(time.time() + int(m.group(1))))
            xdo("type", "--delay", 60, re.sub(r"\{\+(\d+)\}", at, rest))
        elif action == "console":  # console <server command>
            console(rest)
            time.sleep(1)
        else:
            raise SystemExit(f"unknown step: {step}")
        if game.poll() is not None:
            return


def display_brightness():
    """Average brightness (0 to 1) of the middle of the display in client.jpg; black concrete is about 0.03."""
    out = subprocess.run(["convert", "client.jpg", "-crop", "240x80+360+290", "-colorspace", "Gray", "-format", "%[fx:mean]", "info:"],
                         capture_output=True, text=True, check=False).stdout
    return float(out or 0)


# The display's blocks. They must be there before the player joins: two seconds after a join the server
# deletes displays whose blocks are gone, and a slow first join can use up those two seconds.
# With STEPS, and without Nova Audio, a second display stands to the left of the first (see db.py plant-nova pair).
NOVA_AUDIO = os.environ.get("NOVA_AUDIO") == "true"
RIGHT_EDGE = 5 if os.environ.get("STEPS") and not NOVA_AUDIO else 2
BLOCKS = ("forceload add 0 5", f"fill 0 -60 5 {RIGHT_EDGE} -59 5 minecraft:black_concrete")
for block_line in BLOCKS:
    console(block_line)
    time.sleep(3)

failures = []
with open(LOG, "w") as log:
    game = subprocess.Popen(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT)
    deadline = time.time() + 420
    while time.time() < deadline and game.poll() is None and f"{PLAYER} joined the game" not in read(SERVER_LOG):
        time.sleep(2)
        if from_list:
            join_from_server_list()
    if f"{PLAYER} joined the game" not in read(SERVER_LOG):
        failures.append("the client never joined the server")
    else:
        print("joined the server\n" + "\n".join(l for l in read(SERVER_LOG).splitlines() if "logged in with entity id" in l))
        # Put the player in front of the planted display (see db.py plant-nova), looking at it.
        for line in (*BLOCKS, f"gamemode creative {PLAYER}",
                     f"tp {PLAYER} 1.5 -60 1.5 0 0"):
            console(line)
            time.sleep(1)
        end = time.time() + IN_WORLD_SECONDS
        brightness = 0.0
        while time.time() < end and game.poll() is None:
            time.sleep(4)
            # Keep the first screenshot that shows the video.
            if brightness < 0.2:
                screenshot()
                brightness = display_brightness()
        print(f"display brightness: {brightness:.2f}")
        if brightness < 0.2:
            failures.append("the display never showed the video")
        run_steps(os.environ.get("STEPS", ""))
    if game.poll() is not None:
        failures.append(f"the client exited on its own with code {game.returncode}")
    if failures:
        screenshot()
        if game.poll() is None:
            for line in ("display list", "display stats", f"data get entity {PLAYER} Pos"):
                console(line)
            time.sleep(2)
            print("--- server console ---\n" + "\n".join(read(SERVER_LOG).splitlines()[-40:]))
            dump = subprocess.run(["jcmd", str(game.pid), "Thread.print"], capture_output=True, text=True, check=False).stdout
            print("--- player threads ---")
            print("\n\n".join(t for t in dump.split("\n\n") if "com.dreamdisplays" in t or '"MediaPlayer' in t)[:20000])
    if game.poll() is None:
        game.terminate()
        try:
            game.wait(30)
        except subprocess.TimeoutExpired:
            game.kill()

everything = read(LOG)
text = "\n".join(l for l in everything.splitlines() if not re.search(r"/(DEBUG|TRACE)\]", l))
if glob.glob(f"{ROOT}/crash-reports/*"):
    failures.append("the client wrote a crash report")
    print(read(glob.glob(f"{ROOT}/crash-reports/*")[0])[:12000])
checks = {
    "mixin failures": r"FAILED during APPLY|was not applied|InvalidMixinException|MixinApplyError|Mixin apply for mod .* failed",
    "an exception went through Nova Display code": r"(?m)^\s+at .*com\.dreamdisplays\.",
    "Nova Display logged errors": r"(?im)^.*[/ ](?:ERROR|FATAL)\].*(?:dreamdisplays|nova ?display|\[co\.dr\.).*$",
    # Fabric's log lines don't name the logger, so the player's own threads are matched instead.
    "the video player logged errors": r"(?m)^.*\[(?:MediaPlayer|NativeMedia)[^\]]*/ERROR\].*$",
}
for name, pattern in checks.items():
    hits = [m.group(0) for m in re.finditer(pattern, text)]
    if hits:
        failures.append(f"{name}: {hits[0].strip()[:300]}")
if SHADER_PACK and "disabling shaders" in text:
    failures.append("Iris turned the shader pack off")
    start = everything.index("disabling shaders")
    print("--- Iris error ---\n" + everything[max(0, start - 200):start + 6000])
for expected in ("Starting Nova Display", "Protocol v2 negotiated"):
    if expected not in text:
        failures.append(f"the client log never says '{expected}'")

print("--- client WARN/ERROR and Nova Display lines ---")
shown = [l for l in text.splitlines() if re.search(r"[/ ](WARN|ERROR|FATAL)\]|dreamdisplays|nova ?display|\[co\.dr\.|^\s+at com\.dream|Backend library|Iris|shader|Using (graphics|OpenGL|Vulkan)", l, re.I)]
print("\n".join(l[:400] for l in shown[:220]))
if failures:
    print("--- Nova Display debug lines ---")
    nova = [l for l in everything.splitlines() if re.search(r"/DEBUG\]", l) and re.search(r"\[(MediaPlayer|NativeMedia|FFmpeg)|dreamdisplays|\[co\.dr\.|d15b", l)]
    print("\n".join(l[:400] for l in nova[:300]))
    print("--- last client lines ---")
    print("\n".join(l[:400] for l in text.splitlines()[-120:]))
for failure in failures:
    print(f"::error::[client {loader} {mc}] {failure}")
sys.exit(1 if failures else 0)
