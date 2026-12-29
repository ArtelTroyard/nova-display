# nova-audio.py <server dir>: gives the display that db.py plant-nova made a left and a right Nova Audio
# speaker, 6 blocks to each side of its middle. boot-test.yml places their blocks.
import glob, hashlib, json, os, sys, uuid

world = os.path.dirname(glob.glob(f"{sys.argv[1]}/**/level.dat", recursive=True)[0])
player = bytearray(hashlib.md5(b"OfflinePlayer:BootTester").digest())
player[6] = player[6] & 0x0F | 0x30
player[8] = player[8] & 0x3F | 0x80
speakers = [{
    "id": f"00000000-0000-4000-8000-0000000000a{n}", "owner": str(uuid.UUID(bytes=bytes(player))),
    "display": "00000000-0000-4000-8000-00000000d15b", "world": "minecraft:overworld",
    "min": [x, -60, 5], "max": [x, -59, 5], "side": side, "channel": side, "material": "minecraft:gray_concrete",
} for n, (side, x) in enumerate((("LEFT", 7), ("RIGHT", -5)), 1)]
os.makedirs(f"{world}/novaaudio", exist_ok=True)
with open(f"{world}/novaaudio/speakers.json", "w") as f:
    json.dump({"format": 1, "speakers": speakers}, f)
print("planted speakers in", world)
