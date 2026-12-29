#!/usr/bin/env python3
"""Writes the Precursor Trail textures (deterministic; needs Pillow).

Each texture is a 16 x 16 character grid plus a palette, so the art is reviewable as text. Block textures are finished
with the Neroland block style on the way to disk (`block_png.py`). Run from the repository root:

    python3 tools/gen_trail_textures.py          # write the PNGs
    python3 tools/gen_trail_textures.py --check  # fail if a PNG is missing or differs
"""

import struct
import sys
import zlib
from pathlib import Path

import block_png

ROOT = Path(__file__).resolve().parent.parent
TEXTURES = ROOT / "common/src/main/resources/assets/neroruins/textures"

# Shared Precursor palette: pale alloy, slate, cyan glow, amber glow.
PALETTE = {
    ".": (0, 0, 0, 0),
    "k": (24, 26, 34, 255),     # outline
    "s": (62, 68, 84, 255),     # slate
    "S": (92, 100, 120, 255),   # light slate
    "a": (170, 176, 186, 255),  # alloy
    "A": (214, 220, 226, 255),  # bright alloy
    "c": (40, 150, 170, 255),   # cyan
    "C": (120, 230, 240, 255),  # bright cyan
    "w": (236, 252, 255, 255),  # glow core
    "g": (150, 110, 40, 255),   # amber
    "G": (240, 196, 92, 255),   # bright amber
    "d": (40, 44, 58, 255),     # dark slate
}

TEXTURES_SPEC = {
    "item/starlog": [
        "................",
        "....kkkkkkkk....",
        "...kaAAAAAAak...",
        "..kaAssssssAak..",
        "..kAsdcccccsAk..",
        "..kAscCCCCcsAk..",
        "..kAscCwwCcsAk..",
        "..kAscCwwCcsAk..",
        "..kAscCCCCcsAk..",
        "..kAsdcccccsAk..",
        "..kAsdGdGdGsAk..",
        "..kaAssssssAak..",
        "...kaAAAAAAak...",
        "....kkkkkkkk....",
        "................",
        "................",
    ],
    "item/starlog_shard": [
        "................",
        "................",
        "......kk........",
        ".....kAak.......",
        "....kAsCak......",
        "....kAcCsak.....",
        "...kAscwCsak....",
        "...kAcCCcssk....",
        "..kAsccCcsak....",
        "..kAssccssk.....",
        "..kaAsssak......",
        "...kaaaak.......",
        "....kkkk........",
        "................",
        "................",
        "................",
    ],
    "item/precursor_rebreather": [
        "................",
        "................",
        "....kkkkkkkk....",
        "...kaAAAAAAak...",
        "..kAakkkkkkaAk..",
        ".kAak......kaAk.",
        ".kAk........kAk.",
        ".kak........kak.",
        ".kAk........kAk.",
        ".kAak..kk..kaAk.",
        "..kAakkCCkkaAk..",
        "...kaAcwwcAak...",
        "....kkcCCckk....",
        "......kkkk......",
        "................",
        "................",
    ],
    "item/gravity_anchor": [
        "................",
        "......kkkk......",
        ".....kaAAak.....",
        ".....kAsSAk.....",
        "......kaak......",
        ".....kkaakk.....",
        "...kksSaaSskk...",
        "..ksSdccccdSsk..",
        ".ksSdcCwwCcdSsk.",
        ".ksdcCwwwwCcdsk.",
        ".ksSdcCwwCcdSsk.",
        "..ksSdccccdSsk..",
        "...kksSssSskk...",
        ".....kkkkkk.....",
        "................",
        "................",
    ],
    "item/origin_lodestar": [
        "................",
        ".......kk.......",
        "......kAak......",
        "....kkaGgakk....",
        "...kAk.GG.kAk...",
        "...ka.gGGg.ak...",
        "..kkGGGwwGGGkk..",
        ".kAgGwwwwwwGgAk.",
        "..kkGGGwwGGGkk..",
        "...ka.gGGg.ak...",
        "...kAk.GG.kAk...",
        "....kkaGgakk....",
        "......kAak......",
        ".......kk.......",
        "................",
        "................",
    ],
    "block/atmosphere_core_side": [
        "kkkkkkkkkkkkkkkk",
        "kaAAAAAAAAAAAAak",
        "kAssssssssssssAk",
        "kAsddddddddddsAk",
        "kAsdssssssssdsAk",
        "kAsdsddddddsdsAk",
        "kAsdsdSSSSdsdsAk",
        "kAsdsdSddSdsdsAk",
        "kAsdsdSddSdsdsAk",
        "kAsdsdSSSSdsdsAk",
        "kAsdsddddddsdsAk",
        "kAsdssssssssdsAk",
        "kAsddddddddddsAk",
        "kAssssssssssssAk",
        "kaAAAAAAAAAAAAak",
        "kkkkkkkkkkkkkkkk",
    ],
    "block/atmosphere_core_side_active": [
        "kkkkkkkkkkkkkkkk",
        "kaAAAAAAAAAAAAak",
        "kAssssssssssssAk",
        "kAsccccccccccsAk",
        "kAscsssssssscsAk",
        "kAscscccccsscsAk",
        "kAscscCCCCcscsAk",
        "kAscscCwwCcscsAk",
        "kAscscCwwCcscsAk",
        "kAscscCCCCcscsAk",
        "kAscscccccsscsAk",
        "kAscsssssssscsAk",
        "kAsccccccccccsAk",
        "kAssssssssssssAk",
        "kaAAAAAAAAAAAAak",
        "kkkkkkkkkkkkkkkk",
    ],
    "block/atmosphere_core_top": [
        "kkkkkkkkkkkkkkkk",
        "kaAAAAAAAAAAAAak",
        "kAsssssssssssSAk",
        "kAsSkkkkkkkkSsAk",
        "kAskddddddddksAk",
        "kAskdSSSSSSdksAk",
        "kAskdSddddSdksAk",
        "kAskdSdsSdSdksAk",
        "kAskdSdSsdSdksAk",
        "kAskdSddddSdksAk",
        "kAskdSSSSSSdksAk",
        "kAskddddddddksAk",
        "kAsSkkkkkkkkSsAk",
        "kAsssssssssssSAk",
        "kaAAAAAAAAAAAAak",
        "kkkkkkkkkkkkkkkk",
    ],
    "block/atmosphere_core_top_active": [
        "kkkkkkkkkkkkkkkk",
        "kaAAAAAAAAAAAAak",
        "kAsssssssssssSAk",
        "kAsSkkkkkkkkSsAk",
        "kAskccccccccksAk",
        "kAskcCCCCCCcksAk",
        "kAskcCwwwwCcksAk",
        "kAskcCwwwwCcksAk",
        "kAskcCwwwwCcksAk",
        "kAskcCwwwwCcksAk",
        "kAskcCCCCCCcksAk",
        "kAskccccccccksAk",
        "kAsSkkkkkkkkSsAk",
        "kAsssssssssssSAk",
        "kaAAAAAAAAAAAAak",
        "kkkkkkkkkkkkkkkk",
    ],
}


def png(rows):
    """A 16 x 16 RGBA PNG from a character grid, byte-identical for the same input."""
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError("every texture is a 16 x 16 grid")
    raw = bytearray()
    for row in rows:
        raw.append(0)
        for char in row:
            raw.extend(PALETTE[char])

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    header = struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0)
    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
            + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b""))


def main(argv):
    check = "--check" in argv
    stale = []
    for name, rows in TEXTURES_SPEC.items():
        path = TEXTURES / (name + ".png")
        data = png(rows)
        if check:
            same = (block_png.matches(path, data) if block_png.is_block(path)
                    else path.is_file() and path.read_bytes() == data)
            if not same:
                stale.append(str(path.relative_to(ROOT)))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            if block_png.is_block(path):
                block_png.write(path, data)
            else:
                path.write_bytes(data)
    if stale:
        print("stale or missing textures (run tools/gen_trail_textures.py):")
        for path in stale:
            print("  " + path)
        return 1
    print(("checked " if check else "wrote ") + str(len(TEXTURES_SPEC)) + " Precursor Trail textures")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
