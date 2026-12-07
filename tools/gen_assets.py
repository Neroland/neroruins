"""Generate NeroRuins textures, models, and structure assets managed by this script."""
import argparse
import json
import struct
import zlib
from pathlib import Path

from build_templates import SPEC_DIRECTORY, build_template

RESOURCES = Path(__file__).resolve().parents[1] / "common/src/main/resources"
ASSETS = Path("assets/neroruins")
OVERLAY_26_3 = RESOURCES.with_name("resources-26.3")
FOSSIL_NAME = "martian_trace_fossil"
FOSSIL_LOOT = Path(f"data/neroruins/loot_table/blocks/{FOSSIL_NAME}.json")


def png_bytes(pixels):
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    image = b"".join(b"\0" + bytes(c for pixel in row for c in pixel) for row in pixels)
    return (b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(image, 9)) + chunk(b"IEND", b""))


def panel(stage):
    plate = (50, 58, 61)
    dark = (16, 24, 27)
    metal = (86, 92, 94)
    amber = (255, 176, 55)
    amber_edge = (149, 71, 22)
    cyan = (111, 247, 222)
    cyan_edge = (21, 111, 102)
    out = []
    for y in range(16):
        row = []
        for x in range(16):
            color = (58 + ((x * 2 + y * 3) % 8), 66, 67)
            if x in (0, 15) or y in (0, 15):
                color = dark
            elif x in (1, 14) or y in (1, 14):
                color = metal
            elif 3 <= x <= 12 and 3 <= y <= 12:
                color = dark
                if 4 <= x <= 11 and y in (4, 6, 8, 10):
                    index = (y - 4) // 2 + 1
                    if index <= stage:
                        core, edge = (cyan, cyan_edge) if stage == 4 else (amber, amber_edge)
                        color = edge if x in (4, 11) else core
                    else:
                        color = plate
            if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
                color = metal
            row.append((*color, 255))
        out.append(row)
    return out


def black_box():
    transparent = (0, 0, 0, 0)
    out = [[transparent for _ in range(16)] for _ in range(16)]
    for y in range(4, 13):
        for x in range(2, 14):
            if x in (2, 13) and y in (4, 12):
                continue
            if x in (2, 13) or y in (4, 12):
                color = (39, 24, 25)
            elif y <= 6:
                color = (248, 151, 65)
            else:
                color = (193 + (x % 3) * 5, 81, 32)
            if 5 <= x <= 10 and 7 <= y <= 9:
                color = (37, 46, 49)
                if y == 8 and x in (6, 8, 9):
                    color = (123, 244, 222)
            if y == 10 and x in (4, 11):
                color = (252, 175, 89)
            out[y][x] = (*color, 255)
    for y, x in ((3, 10), (2, 10), (2, 11)):
        out[y][x] = (169, 182, 182, 255)
    return out


def json_bytes(document):
    return (json.dumps(document, indent=2) + "\n").encode("utf-8")


def fossil_display_face():
    """Engraved tracks in red shale, mounted behind a teal inspection bezel."""
    marks = {}
    toes = ((-2, -2), (0, -3), (2, -2), (-1, -1), (0, -1), (1, -1), (0, 0), (0, 1))
    for index, (cx, cy) in enumerate(((6, 11), (10, 7), (6, 5))):
        for dx, dy in toes:
            x, y = cx + (-dx if index == 1 else dx), cy + dy
            marks[x, y] = ((246, 211, 157) if dy < 0 else (205, 155, 102))
    pixels = []
    for y in range(16):
        row = []
        for x in range(16):
            grain = ((x * 17 + y * 13 + (x ^ y) * 5) % 13)
            if x == 0 or x == 15 or y == 0 or y == 15:
                color = (21, 33, 37)
            elif x in (1, 14) or y in (1, 13):
                color = (90, 116, 115) if x == 1 or y == 1 else (42, 60, 64)
            elif y == 14:
                color = (247, 167, 73) if x in (3, 4, 5) else (94, 194, 176) if x in (11, 12) else (35, 48, 51)
            else:
                stratum = 9 if (x + y * 4) % 13 < 3 else 0
                color = (103 + grain + stratum, 52 + grain + stratum, 38 + grain)
                if (x, y + 1) in marks:
                    color = (72, 39, 31)
                if (x, y) in marks:
                    color = marks[x, y]
            row.append((*color, 255))
        pixels.append(row)
    return pixels


def fossil_display_housing():
    out = []
    for y in range(16):
        row = []
        for x in range(16):
            grain = ((x * 3 + y * 5) ^ x) % 7
            color = (35 + grain, 48 + grain, 49 + grain)
            if x == 0 or y == 0:
                color = (76, 96, 95)
            if x == 15 or y in (11, 15):
                color = (21, 30, 33)
            if y in (4, 5, 7, 8) and 4 <= x <= 11:
                color = (26, 39, 41)
            if y == 13 and x in (3, 4, 5, 12):
                color = (82, 167, 153)
            row.append((*color, 255))
        out.append(row)
    return out


def fossil_display_assets():
    name = FOSSIL_NAME
    stem = f"block/{name}"
    block_id = f"neroruins:{stem}"
    variants = {}
    for direction, angle in zip(("north", "east", "south", "west"), (0, 90, 180, 270)):
        variants[f"facing={direction}"] = {"model": block_id, **({"y": angle} if angle else {})}

    def element(start, end, display=False):
        sides = ("north", "south", "east", "west", "up", "down")
        faces = {side: {"texture": "#housing"} for side in sides}
        if display:
            faces["north"] = {"texture": "#sample", "uv": [0, 0, 16, 16]}
        return {"from": start, "to": end, "faces": faces}

    yield ASSETS / f"textures/{stem}.png", png_bytes(fossil_display_face())
    yield ASSETS / f"textures/{stem}_housing.png", png_bytes(fossil_display_housing())
    yield ASSETS / f"blockstates/{name}.json", json_bytes({"variants": variants})
    yield ASSETS / f"models/{stem}.json", json_bytes({
        "parent": "minecraft:block/block",
        "ambientocclusion": False,
        "textures": {
            "particle": f"{block_id}_housing",
            "housing": f"{block_id}_housing",
            "sample": block_id,
        },
        "elements": [
            element([1, 0, 1], [15, 2, 15]),
            element([3, 2, 6], [13, 5, 12]),
            element([2, 3, 4], [14, 14, 8], display=True),
            element([4, 5, 8], [12, 12, 10]),
        ],
    })
    yield ASSETS / f"models/item/{name}.json", json_bytes({"parent": block_id})
    yield ASSETS / f"items/{name}.json", json_bytes({
        "model": {"type": "minecraft:model", "model": f"neroruins:item/{name}"},
    })
    yield FOSSIL_LOOT, fossil_loot_bytes(modern=False)


def fossil_loot_bytes(*, modern):
    condition = ({"condition": {"type": "minecraft:survives_explosion"}} if modern
                 else {"conditions": [{"condition": "minecraft:survives_explosion"}]})
    return json_bytes({
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": f"neroruins:{FOSSIL_NAME}"}],
            **condition,
        }],
    })


def generated_overlay_assets():
    yield FOSSIL_LOOT, fossil_loot_bytes(modern=True)


def generated_assets():
    yield from fossil_display_assets()

    variants = {"sealed=false,recovery_light=0": {"model": "neroruins:block/vault_cache_open"}}
    for frame in range(1, 5):
        stem = f"block/vault_recovery_{frame}"
        texture = f"neroruins:{stem}"
        variants[f"sealed=false,recovery_light={frame}"] = {"model": texture}
        yield ASSETS / f"textures/{stem}.png", png_bytes(panel(frame))
        yield ASSETS / f"models/{stem}.json", json_bytes({
            "parent": "minecraft:block/cube_bottom_top",
            "textures": {
                "top": texture,
                "bottom": "neroruins:block/vault_cache_bottom",
                "side": texture,
                "particle": "neroruins:block/vault_cache_side",
            },
        })
    for frame in range(5):
        variants[f"sealed=true,recovery_light={frame}"] = {"model": "neroruins:block/vault_cache"}
    yield ASSETS / "blockstates/vault_cache.json", json_bytes({"variants": variants})

    black_box_id = "neroruins:item/rover_black_box"
    yield ASSETS / "textures/item/rover_black_box.png", png_bytes(black_box())
    yield ASSETS / "models/item/rover_black_box.json", json_bytes({
        "parent": "minecraft:item/generated",
        "textures": {"layer0": black_box_id},
    })
    yield ASSETS / "items/rover_black_box.json", json_bytes({
        "model": {"type": "minecraft:model", "model": black_box_id},
    })

    rover, = json.loads((SPEC_DIRECTORY / "frontier_rover.json").read_text(encoding="utf-8"))["templates"]
    nbt = build_template(rover)
    # Normalize gzip's OS header byte to match the shipped file on every platform.
    yield Path("data/neroruins/structure/frontier_rover.nbt"), nbt[:9] + b"\x03" + nbt[10:]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify checked-in assets without rewriting them")
    args = parser.parse_args()
    stale = []
    for root, outputs in ((RESOURCES, generated_assets()), (OVERLAY_26_3, generated_overlay_assets())):
        for relative_path, content in outputs:
            path = root / relative_path
            if args.check:
                if not path.is_file() or path.read_bytes() != content:
                    stale.append(f"{root.name}/{relative_path.as_posix()}")
            else:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(content)
    if stale:
        parser.exit(1, "Run python tools/gen_assets.py to regenerate:\n" + "\n".join(stale) + "\n")


if __name__ == "__main__":
    main()
