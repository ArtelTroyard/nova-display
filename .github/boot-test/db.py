# db.py plant|check <server dir>: plants a display row in whatever schema the
# original mod created, or checks it survived the Nova Display migration.
# db.py plant-nova <server dir> <video url> [pair]: plants the row in Nova Display's own database;
# with "pair", two synced displays side by side, linked with each other, for looking at Sync Groups and the Admin screen.
import glob, os, sqlite3, sys, uuid
mode, root = sys.argv[1], sys.argv[2]
# The original mod writes <world>/dreamdisplays/dreamdisplays.db; Nova Display moves it to
# <world>/novadisplay/novadisplay.db on its first boot (#36).
name = "dreamdisplays.db" if mode == "plant" else "novadisplay.db"
video = sys.argv[3] if len(sys.argv) > 3 else "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
dbs = glob.glob(f"{root}/**/{name}", recursive=True)
if not dbs:
    sys.exit(f"no {name} under {root}")
# The plugin stores Bukkit's world name, the mods the dimension id.
world = "world" if os.path.isdir(f"{root}/plugins") else "minecraft:overworld"
if mode == "check":
    leftover = glob.glob(f"{root}/**/dreamdisplays.db", recursive=True)
    if leftover:
        sys.exit(f"the old database was not moved: {leftover}")
con = sqlite3.connect(dbs[0])
tables = [r[0] for r in con.execute("select name from sqlite_master where type='table'")]
table = next(t for t in tables if "videoCode" in [c[1] for c in con.execute(f'pragma table_info("{t}")')])
cols = {c[1]: c for c in con.execute(f'pragma table_info("{table}")')}
print(f"{dbs[0]} table={table} columns={list(cols)}")
ID = uuid.UUID("00000000-0000-4000-8000-00000000d15b").bytes

def pack_pos(x, y, z):
    return ((x & 0x3FFFFFF) << 38) | ((z & 0x3FFFFFF) << 12) | (y & 0xFFF)

def signed64(v):
    return v - (1 << 64) if v >= 1 << 63 else v

if mode != "check":
    # Facing 0 is north (StoragePackingUtil), towards the spot client.py puts the player on.
    values = {
        "id": ID, "ownerId": uuid.uuid4().bytes,
        "videoCode": video,
        "world": world,
        "pos1": signed64(pack_pos(0, -60, 5)), "pos2": signed64(pack_pos(2, -59, 5)),
        "size": (3 << 32) | 2, "facing": 0, "isSync": 0,
    }
    for name, c in cols.items():
        if name not in values and c[3] and c[4] is None:  # NOT NULL without default
            t = (c[2] or "").upper()
            values[name] = 0 if ("INT" in t or "BOOL" in t) else ("" if "CHAR" in t or "TEXT" in t else b"")
    values = {k: v for k, v in values.items() if k in cols}
    rows = [values]
    if sys.argv[4:5] == ["pair"]:
        values["name"] = "Lobby right"
        second = {
            **values, "id": uuid.UUID("00000000-0000-4000-8000-00000000d15c").bytes,
            "pos1": signed64(pack_pos(3, -60, 5)), "pos2": signed64(pack_pos(5, -59, 5)), "name": "Lobby left",
        }
        rows = [values, second]
        for row in rows:
            row.update(isSync=1)  # read as synced while the mode column holds its default
        if "linkedTo" in cols:
            values["linkedTo"], second["linkedTo"] = second["id"], values["id"]
    q = f'insert into "{table}" ({",".join(values)}) values ({",".join("?" * len(values))})'
    con.executemany(q, [[row[k] for k in values] for row in rows])
    con.commit()
    print("planted", rows)
else:
    for new_col in ("loop", "powered", "audioRange", "linkedTo", "queue"):
        if new_col not in cols:
            sys.exit(f"Nova Display migration did not add column {new_col}")
    row = con.execute(f'select videoCode, loop, powered, audioRange, linkedTo from "{table}" where id=?', (ID,)).fetchone()
    if row is None:
        sys.exit("the planted original-mod display row is gone after the Nova Display boot")
    print("row after Nova Display boot:", row)
    if row[0] != "https://www.youtube.com/watch?v=dQw4w9WgXcQ":
        sys.exit("planted row's video changed")
