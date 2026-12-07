"""Generate the Frontier Recovery panel stages and black-box item sprite."""
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "common/src/main/resources/assets/neroruins/textures"


def save_png(path, pixels):
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    path.parent.mkdir(parents=True, exist_ok=True)
    image = b"".join(b"\0" + bytes(c for pixel in row for c in pixel) for row in pixels)
    path.write_bytes(b"\x89PNG\r\n\x1a\n"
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


if __name__ == "__main__":
    for frame in range(1, 5):
        save_png(ROOT / "block" / f"vault_recovery_{frame}.png", panel(frame))
    save_png(ROOT / "item" / "rover_black_box.png", black_box())
