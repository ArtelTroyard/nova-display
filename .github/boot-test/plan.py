# plan.py <mc|all> <client tries>: prints the job matrices for boot-test.yml as GITHUB_OUTPUT lines.
# Everything comes from versions.json: which loaders a version has, and the Java it runs on.
import json, os, subprocess, sys

with open("versions.json") as f:
    versions = json.load(f)["versions"]
wanted, tries = sys.argv[1], int(sys.argv[2])
if wanted != "all" and wanted not in versions:
    sys.exit(f"{wanted} is not in versions.json; use 'all' or one of {sorted(versions)}")
here = os.path.dirname(os.path.abspath(__file__))
PAPER_MIN = (1, 20, 1)  # the oldest Paper the plugin supports (README, #106)

mods, plugins = [], []
for mc, props in versions.items():
    if wanted not in ("all", mc):
        continue
    java = props["java.version"]
    for loader, prop in (("fabric", "fabric.api.version"), ("neoforge", "neoforge.version"), ("forge", "forge.version")):
        if prop in props:
            mods.append({"loader": loader, "mc": mc, "java": java})
    if tuple(int(p) for p in mc.split(".")) < PAPER_MIN:
        continue
    # Paper from 1.20.5 on needs Java 21, which is what versions.json lists from 1.21.1 up.
    for project in ("paper", "folia"):
        found = subprocess.run([sys.executable, f"{here}/papermc.py", project, mc], capture_output=True, text=True)
        if found.returncode == 0:
            plugins.append({"project": project, "mc": mc, "java": java})
        else:
            print(f"::warning::No {project} build for {mc}, skipped: {found.stderr.strip()[:300]}")

# Nova Audio only exists for Fabric, and the shader pack test is set up for Fabric.
fabric_only = os.environ.get("NOVA_AUDIO") == "true" or os.environ.get("SHADER_PACK")
playing = [mod for mod in mods if mod["loader"] == "fabric" or not fabric_only]
clients = [{**mod, "try": n} for mod in playing for n in range(1, tries + 1)]
with open(os.environ["GITHUB_OUTPUT"], "a") as f:
    for name, value in (("mods", mods), ("clients", clients), ("plugins", plugins)):
        print(name, json.dumps(value))
        f.write(f"{name}={json.dumps(value)}\n")
