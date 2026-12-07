"""Generate NeroRuins textures, models, and structure assets managed by this script."""
import argparse
import json
import struct
import zlib
from pathlib import Path

from build_templates import SPEC_DIRECTORY, build_template

RESOURCES = Path(__file__).resolve().parents[1] / "common/src/main/resources"
ASSETS = Path("assets/neroruins")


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


def generated_assets():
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
    for relative_path, content in generated_assets():
        path = RESOURCES / relative_path
        if args.check:
            if not path.is_file() or path.read_bytes() != content:
                stale.append(relative_path.as_posix())
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(content)
    if stale:
        parser.exit(1, "Run python tools/gen_assets.py to regenerate:\n" + "\n".join(stale) + "\n")


if __name__ == "__main__":
    main()
