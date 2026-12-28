#!/usr/bin/env python3
"""Writes the art of the sealed sites (deterministic; needs Pillow).

The Precursor Gate (frame, core, veil), the Relic Bench, the Expedition Keys, the three relics, the Warden
Sentinel's spawn egg, and the Warden Sentinel itself: its 128 x 128 texture, its glow texture and the cube list of
`client/WardenModel.java` (between the `gen:begin` / `gen:end` markers) all come from the one part table below, so
the texture can never drift from the model. Block and item JSON is written here too. Block
textures are finished with the Neroland block style on the way to disk (`block_png.py`). Run from the repository root:

    python3 tools/gen_sealed_site_art.py          # write the PNGs, the JSON and the model's cube list
    python3 tools/gen_sealed_site_art.py --check  # fail if a file is missing or differs

Edit this script, never its output. `tools/check_model_textures.py` then checks that every model finds its textures.
"""

import json
import math
import struct
import sys
import zlib
from pathlib import Path

import block_png

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "common/src/main/resources/assets/neroruins"
MODEL_JAVA = ROOT / "common/src/main/java/za/co/neroland/neroruins/client/WardenModel.java"
NS = "neroruins"

# ---------------------------------------------------------------------------------------------------------------
# Palette: near-black Precursor alloy, slate, pale alloy trim, cyan glow, violet, amber.
# ---------------------------------------------------------------------------------------------------------------
K0 = (10, 11, 16)
K1 = (19, 20, 28)
K2 = (28, 30, 41)
K3 = (39, 42, 56)
K4 = (54, 58, 76)
K5 = (76, 82, 104)
P0 = (104, 112, 128)
P1 = (142, 150, 164)
P2 = (184, 191, 202)
P3 = (226, 231, 237)
C0 = (14, 62, 82)
C1 = (26, 122, 150)
C2 = (64, 196, 220)
C3 = (146, 238, 248)
CW = (236, 252, 255)
V0 = (48, 36, 92)
V1 = (84, 60, 150)
V2 = (128, 98, 208)
V3 = (184, 156, 246)
A0 = (92, 58, 20)
A1 = (150, 98, 32)
A2 = (222, 156, 54)
A3 = (252, 212, 116)
R1 = (176, 38, 46)
R2 = (250, 98, 88)
CLEAR = (0, 0, 0, 0)


def mul(colour, percent):
    """A colour scaled by a whole percentage, clamped."""
    return tuple(max(0, min(255, (c * percent + 50) // 100)) for c in colour[:3])


def mix(a, b, t256):
    """a towards b by t256 / 256, in whole numbers."""
    return tuple((a[i] * (256 - t256) + b[i] * t256 + 128) // 256 for i in range(3))


def noise(x, y, seed):
    """A repeatable 0..255 value for a cell; no random module, so every machine agrees."""
    n = (x * 374761393 + y * 668265263 + seed * 2246822519 + 3266489917) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return (n ^ (n >> 16)) & 0xFF


class Img:
    """An RGBA image with a second flag per pixel: is this pixel part of the glow texture."""

    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = [CLEAR] * (w * h)
        self.glow = [False] * (w * h)

    def put(self, x, y, colour, glow=False):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y * self.w + x] = colour if len(colour) == 4 else (colour[0], colour[1], colour[2], 255)
            self.glow[y * self.w + x] = glow

    def get(self, x, y):
        return self.px[y * self.w + x] if 0 <= x < self.w and 0 <= y < self.h else CLEAR

    def view(self, x=0, y=0, w=None, h=None):
        return View(self, x, y, self.w if w is None else w, self.h if h is None else h)

    def png(self, glow_only=False):
        raw = bytearray()
        for y in range(self.h):
            raw.append(0)
            for x in range(self.w):
                i = y * self.w + x
                raw.extend(self.px[i] if (not glow_only or self.glow[i]) else CLEAR)

        def chunk(kind, data):
            return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

        header = struct.pack(">IIBBBBB", self.w, self.h, 8, 6, 0, 0, 0)
        return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
                + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b""))


class View:
    """A clipped window onto an image; painters work in the window's own coordinates."""

    def __init__(self, img, x, y, w, h):
        self.img, self.x, self.y, self.w, self.h = img, x, y, w, h

    def put(self, x, y, colour, glow=False):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.img.put(self.x + x, self.y + y, colour, glow)

    def get(self, x, y):
        return self.img.get(self.x + x, self.y + y)

    def rect(self, x, y, w, h, colour, glow=False):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.put(xx, yy, colour, glow)

    def hline(self, x, y, n, colour, glow=False):
        self.rect(x, y, n, 1, colour, glow)

    def vline(self, x, y, n, colour, glow=False):
        self.rect(x, y, 1, n, colour, glow)

    def frame(self, x, y, w, h, colour, glow=False):
        self.hline(x, y, w, colour, glow)
        self.hline(x, y + h - 1, w, colour, glow)
        self.vline(x, y, h, colour, glow)
        self.vline(x + w - 1, y, h, colour, glow)

    def view(self, x, y, w, h):
        return View(self.img, self.x + x, self.y + y, w, h)

    def grid(self, rows, palette, x=0, y=0, glow=""):
        for j, row in enumerate(rows):
            for i, char in enumerate(row):
                if char != " ":
                    self.put(x + i, y + j, palette[char], char in glow)


def plate(v, base, seed=0, light=118, dark=78, grain=3, bevel=True):
    """A shaded metal panel: lighter towards the top, a faint brushed grain, a lit top-left and a shaded
    bottom-right edge. This is the base of every hull surface; flat fills are never used for metal."""
    for y in range(v.h):
        ramp = 108 - (16 * y) // max(1, v.h - 1)
        for x in range(v.w):
            g = (noise(x // 2, y, seed) * (2 * grain + 1)) // 256 - grain
            v.put(x, y, mul(base, ramp + g))
    if bevel and v.w >= 3 and v.h >= 3:
        v.hline(0, 0, v.w, mul(base, light + 14))
        v.vline(0, 1, v.h - 1, mul(base, light))
        v.hline(1, v.h - 1, v.w - 1, mul(base, dark - 12))
        v.vline(v.w - 1, 1, v.h - 1, mul(base, dark))
        v.put(0, 0, mul(base, light + 30))


def rivet(v, x, y, colour=P1):
    v.put(x, y, colour)
    v.put(x + 1, y + 1, K0)


# ---------------------------------------------------------------------------------------------------------------
# Precursor Gate: frame and core faces (16 x 16; the models add the real depth).
# ---------------------------------------------------------------------------------------------------------------
def gate_base(seed):
    """What the frame and the core share: the body panel, the raised edge beams and the pale corner caps."""
    img = Img(16, 16)
    v = img.view()
    plate(v, K2, seed, bevel=False)
    # body panel, one step down from the beams
    plate(v.view(2, 2, 12, 12), K2, seed + 1, light=96, dark=70)
    # edge beams: a lit outer line and a darker inner one
    for i in range(16):
        v.put(i, 0, K4)
        v.put(0, i, K4)
        v.put(i, 15, K3)
        v.put(15, i, K3)
    for i in range(1, 15):
        v.put(i, 1, K3)
        v.put(1, i, K3)
        v.put(i, 14, K1)
        v.put(14, i, K1)
    # pale chamfered corner caps
    cap = ["321", "21 ", "1  "]
    tone = {"3": P3, "2": P2, "1": P1}
    for flip_x in (False, True):
        for flip_y in (False, True):
            for j, row in enumerate(cap):
                for i, char in enumerate(row):
                    if char != " ":
                        colour = tone[char] if not (flip_x or flip_y) else mul(tone[char], 86 if flip_x != flip_y else 72)
                        v.put(15 - i if flip_x else i, 15 - j if flip_y else j, colour)
    return img


def gate_frame():
    """A heavy alloy block: a recessed channel ring round a raised boss, with stubs that meet the next block's."""
    img = gate_base(11)
    v = img.view()
    # channel bed (the shadow of the groove) and the glowing ring
    v.frame(3, 3, 10, 10, K0)
    v.frame(4, 4, 8, 8, C2)
    v.hline(5, 11, 6, C1)
    v.vline(11, 5, 6, C1)
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        v.put(x, y, C3)
    # stubs to the four edges
    for i in range(0, 4):
        bright = C1 if i >= 2 else mul(C1, 70)
        v.put(7, i, bright)
        v.put(8, i, mul(bright, 78))
        v.put(7, 15 - i, mul(bright, 86))
        v.put(8, 15 - i, mul(bright, 66))
        v.put(i, 7, bright)
        v.put(i, 8, mul(bright, 78))
        v.put(15 - i, 7, mul(bright, 86))
        v.put(15 - i, 8, mul(bright, 66))
    v.put(7, 4, C3)
    v.put(4, 7, C3)
    # the boss: a raised plate with a pale lozenge
    plate(v.view(5, 5, 6, 6), K3, 12, light=150, dark=62)
    v.put(7, 7, P3)
    v.put(8, 7, P2)
    v.put(7, 8, P2)
    v.put(8, 8, P0)
    v.put(6, 9, K0)
    v.put(9, 6, K5)
    return img


KEYHOLE = [  # the socket on the core's front and back: a collar (o) round a keyhole (#), on a plate (p)
    " pppppp ",
    "ppoooopp",
    "po####op",
    "po####op",
    "po####op",
    "ppo##opp",
    "ppo##opp",
    "po####op",
    "poooooop",
    " pppppp ",
]


def gate_core_front(is_open):
    img = gate_base(21)
    v = img.view()
    line, line_dark = (C2, C1) if is_open else (C0, mul(C0, 70))
    # side channels at the height of the frame's stubs, and one up to the veil
    for i in range(0, 4):
        v.put(i, 7, line)
        v.put(i, 8, line_dark)
        v.put(15 - i, 7, line)
        v.put(15 - i, 8, line_dark)
    v.put(7, 0, line)
    v.put(8, 0, line_dark)
    v.put(7, 1, line)
    v.put(8, 1, line_dark)
    v.put(7, 2, line)
    v.put(8, 2, line_dark)
    for j, row in enumerate(KEYHOLE):
        for i, char in enumerate(row):
            x, y = 4 + i, 3 + j
            if char == "p":
                v.put(x, y, mul(K4, 112 - 5 * j))
            elif char == "o":
                v.put(x, y, mul(P2, 112 - 6 * j + (10 if i < 4 else -8)))
            elif char == "#":
                if is_open:
                    edge = (i in (2, 5) and j < 5) or j in (2, 7) or (i in (3, 4) and j in (5, 6))
                    v.put(x, y, CW if not edge or (i in (3, 4) and 3 <= j <= 6) else C3)
                else:
                    v.put(x, y, K0)
    v.put(4, 3, K4)
    if not is_open:
        v.put(7, 6, C0)      # a faint glint deep in the socket
        v.put(8, 9, mul(C0, 70))
    # amber status pips and a vent under the socket
    for x in (3, 12):
        v.put(x, 13, A3 if is_open else A1)
        v.put(x, 12, A2 if is_open else A0)
    return img


def gate_core_top(is_open):
    img = gate_base(31)
    v = img.view()
    # the emitter slit the veil rises from, held by pale brackets
    v.rect(2, 6, 12, 4, K0)
    if is_open:
        v.hline(2, 6, 12, C1)
        v.hline(2, 9, 12, C1)
        v.hline(2, 7, 12, C3)
        v.hline(2, 8, 12, CW)
        v.hline(4, 7, 8, CW)
    else:
        v.hline(3, 7, 10, C0)
        v.hline(3, 8, 10, mul(C0, 70))
    for x in (2, 13):
        v.vline(x, 5, 6, P2)
        v.put(x, 5, P3)
        v.put(x, 10, P0)
    v.hline(6, 4, 4, K4)
    v.hline(6, 11, 4, K1)
    for x, y in ((4, 3), (11, 3), (4, 12), (11, 12)):
        v.put(x, y, A3 if is_open else A1)
    return img


def tsin(k, n):
    """sin(2 pi k / n), rounded so every platform's libm gives the same value."""
    return round(math.sin(2.0 * math.pi * (k % n) / n), 6)


VEIL_FRAMES = 16
VEIL_TONES = [  # dark to bright: violet depths, cyan body, white crests; alpha rises with the light
    (44, 30, 110, 96), (70, 52, 160, 112), (84, 86, 200, 124), (52, 138, 206, 136),
    (64, 190, 224, 150), (128, 230, 246, 170), (226, 250, 255, 200),
]


def gate_veil():
    """The veil: 16 frames of 16 x 16 that tile in both directions and loop. Slow diagonal folds of violet and
    cyan, thin crests that climb, and a few sparks. Every wave has a whole number of periods per tile and per
    loop, which is what makes it seamless over the 3 x 3 opening."""
    img = Img(16, 16 * VEIL_FRAMES)
    for f in range(VEIL_FRAMES):
        for y in range(16):
            for x in range(16):
                a = tsin(x + 2 * y + f, 16)                 # broad diagonal fold
                b = tsin(2 * x - y + 2 * f + 3, 16)         # a faster counter fold
                c = tsin(3 * y + 2 * f + int(2 * tsin(x, 16) + 2), 16)   # rising ripples, bent by the column
                light = 0.46 + 0.24 * a + 0.16 * b + 0.14 * c
                tone = int(max(0.0, min(0.999, light)) * (len(VEIL_TONES) - 1))
                spark = noise(x, (y + f) % 16, 77)          # sparks ride upwards one pixel a frame
                if spark > 249:
                    tone = len(VEIL_TONES) - 1
                elif spark > 243 and tone < len(VEIL_TONES) - 2:
                    tone += 1
                img.put(x, f * 16 + y, VEIL_TONES[tone])
    return img


# ---------------------------------------------------------------------------------------------------------------
# Items (16 x 16). Each is a character grid without its outline; the outline is added round the shape.
# ---------------------------------------------------------------------------------------------------------------
OUTLINE = (12, 13, 19)
ITEM_PALETTE = {
    "k": OUTLINE, "d": K2, "s": K3, "S": K5, "a": P1, "A": P2, "W": P3, "p": P0,
    "c": C1, "C": C3, "w": CW, "g": A1, "G": A3, "h": A2, "v": V1, "V": V2, "U": V3, "u": V0,
    "r": R1, "R": R2, "e": C2,
}
KEY_GLOW = {  # tier: dark, bright, core
    1: ((26, 122, 150), (110, 228, 240), (236, 252, 255)),
    2: ((30, 132, 64), (116, 232, 124), (232, 255, 226)),
    3: ((98, 64, 180), (178, 142, 250), (242, 232, 255)),
    4: ((182, 106, 22), (250, 196, 84), (255, 244, 208)),
    5: ((196, 38, 46), (255, 120, 104), (255, 252, 248)),
}


def item(rows, palette=None, outline=True):
    palette = palette or ITEM_PALETTE
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError("every item is a 16 x 16 grid")
    img = Img(16, 16)
    for y, row in enumerate(rows):
        for x, char in enumerate(row):
            if char != ".":
                img.put(x, y, palette[char])
    if outline:
        solid = [[rows[y][x] != "." for x in range(16)] for y in range(16)]
        for y in range(16):
            for x in range(16):
                if solid[y][x]:
                    continue
                near = any(0 <= x + dx < 16 and 0 <= y + dy < 16 and solid[y + dy][x + dx]
                           for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if near:
                    img.put(x, y, OUTLINE)
    return img


def expedition_key(tier):
    """One family: a ring bow, a diagonal shaft, bits, and a crystal tip. Each tier adds a part and changes the
    glow: 1 one bit; 2 two bits and a lit bow; 3 a guard and an inlaid shaft; 4 a pronged crown and a third bit;
    5 a double crown, a winged bow and loose sparks."""
    g = [["."] * 16 for _ in range(16)]

    def put(x, y, char):
        if 0 <= x < 16 and 0 <= y < 16:
            g[y][x] = char

    # shaft, lower left to upper right
    for r in range(4, 10):
        put(15 - r, r, "A")
        put(16 - r, r, "S" if tier < 3 else ("c" if r in (5, 7) else "C"))
    # bow: a ring with a stone
    for x, y, char in ((3, 10, "A"), (4, 10, "W"), (5, 10, "A"), (6, 10, "S"), (2, 11, "A"), (6, 11, "S"),
                       (2, 12, "A"), (6, 12, "S"), (2, 13, "a"), (6, 13, "s"), (3, 14, "a"), (4, 14, "s"),
                       (5, 14, "s")):
        put(x, y, char)
    for x in (3, 4, 5):
        for y in (11, 12, 13):
            put(x, y, "k")
    put(4, 12, "c" if tier == 1 else "w")
    if tier >= 2:
        for x, y in ((4, 11), (3, 12), (5, 12), (4, 13)):
            put(x, y, "C" if tier >= 3 else "c")
    # bits
    put(12, 6, "a")
    if tier >= 2:
        put(13, 6, "A")
        put(10, 8, "a")
        put(11, 8, "A")
    if tier >= 4:
        put(13, 7, "a")
        put(11, 9, "a")
        put(9, 10, "a")
        put(10, 10, "A")
    # guard across the shaft, by the bow
    if tier >= 3:
        put(6, 7, "A")
        put(5, 6, "a")
        put(9, 10 if tier == 3 else 11, "p")
        put(4, 5, "C" if tier >= 4 else "a")
    # tip
    put(12, 3, "A")
    put(13, 4, "C")
    put(13, 3, "C")
    put(14, 3, "w" if tier < 3 else "C")
    put(13, 2, "C")
    put(14, 2, "C" if tier < 3 else "w")
    if tier >= 3:
        put(14, 1, "C")
        put(15, 2, "C")
        put(14, 4, "c")
        put(12, 2, "c")
    if tier >= 4:
        put(11, 2, "W")      # crown prongs
        put(11, 1, "A")
        put(14, 5, "W")
        put(15, 5, "A")
        put(12, 1, "c")
    if tier >= 5:
        put(15, 1, "w")
        put(13, 0, "C")
        put(15, 3, "C")
        put(10, 0, "C")      # loose sparks
        put(15, 7, "C")
        put(8, 3, "c")
        put(1, 9, "A")       # winged bow
        put(0, 10, "a")
        put(7, 14, "A")
        put(6, 15, "a")
        put(1, 14, "c")
    palette = dict(ITEM_PALETTE)
    palette["c"], palette["C"], palette["w"] = KEY_GLOW[tier]
    return item(["".join(row) for row in g], palette)


ITEM_GRIDS = {
    # A flat medallion of woven lattice: pale rim, dark field, a cyan knot with violet nodes.
    "lattice_sigil": [
        "................",
        "................",
        ".....WAAAAa.....",
        "....Assssssa....",
        "...AsdvCCvdsa...",
        "..AsdCCddCCdsa..",
        "..AsvCdVVdCvsp..",
        "..AsCddwwddCsp..",
        "..AsCddwwddCsp..",
        "..asvCdVVdCvsp..",
        "..asdCCddCCdsp..",
        "...asdvCCvdsp...",
        "....assssssp....",
        ".....aapppp.....",
        "................",
        "................",
    ],
    # A squat idol of violet stone on a pale plinth, amber eyes, a ringing crystal in its chest.
    "resonant_idol": [
        "................",
        "......UVVv......",
        ".....UVVVVv.....",
        ".....VGvvGu.....",
        ".....VvVVvu.....",
        "......vuuu......",
        "....UVVCCVVv....",
        "...UVvCwwCvVv...",
        "...VVvCwwCvvu...",
        "...Vv.vCCu.vu...",
        "...Vu.Vvvu.vu...",
        "......VVvu......",
        ".....UVvvuu.....",
        "....WAAAAAAa....",
        "....aaapppps....",
        "................",
    ],
    # A jagged piece of the Warden's armour, still hot along the break.
    "wardens_splinter": [
        "................",
        "...........WA...",
        "..........AsSd..",
        ".........AsRdd..",
        "........WsRwdS..",
        ".......AssRsd...",
        "......AsdRwsd...",
        ".....WssRRdS....",
        ".....AsRwdd.....",
        "....AsdRsd......",
        "...WssRwd.......",
        "...AsdRd........",
        "..AssdS.........",
        "..asdd..........",
        "...dd...........",
        "................",
    ],
}

EGG = [  # the Sentinel eggs' own shape; a crown band and the Warden's colours make it this one's
    "................",
    "......aaaa......",
    ".....aabbaa.....",
    "....aabccbaa....",
    "....aPbPPbPa....",
    "...aaPPPPPPaa...",
    "...abppppppba...",
    "...abdbbbvbba...",
    "...abbebbbbda...",
    "...abbbbbbbba...",
    "...abvbbdbbba...",
    "...aabbbbbeaa...",
    "....abbvbbba....",
    "....aabbbbaa....",
    ".....aabbaa.....",
    "......aaaa......",
]
EGG_PALETTE = {"a": OUTLINE, "b": K3, "c": K5, "P": P2, "p": P0, "d": C2, "e": C3, "v": V2}

ITEM_NAMES = (["expedition_key_%d" % t for t in range(1, 6)]
              + ["lattice_sigil", "resonant_idol", "wardens_splinter", "warden_sentinel_spawn_egg"])


# ---------------------------------------------------------------------------------------------------------------
# Boxes: the unwrap shared by the Relic Bench's elements and the Warden's cubes (Minecraft's own box layout).
# ---------------------------------------------------------------------------------------------------------------
class Skin:
    """One unwrapped box (dx, dy, dz) at (u, v) on a sheet. Faces are views in the layout Minecraft uses for
    entity cubes: top and bottom above, then west, north, east, south in one strip."""

    def __init__(self, name, dx, dy, dz):
        self.name, self.dx, self.dy, self.dz = name, dx, dy, dz
        self.u = self.v = 0

    def size(self):
        return 2 * (self.dx + self.dz), self.dz + self.dy

    def rects(self):
        u, v, dx, dy, dz = self.u, self.v, self.dx, self.dy, self.dz
        return {
            "top": (u + dz, v, dx, dz), "bottom": (u + dz + dx, v, dx, dz),
            "west": (u, v + dz, dz, dy), "north": (u + dz, v + dz, dx, dy),
            "east": (u + dz + dx, v + dz, dz, dy), "south": (u + dz + dx + dz, v + dz, dx, dy),
        }

    def faces(self, img):
        return {face: img.view(*rect) for face, rect in self.rects().items()}


def pack(skins, width, height):
    """Shelf packing, tallest first; the order is fixed, so the sheet is too."""
    x = y = shelf = 0
    for skin in sorted(skins, key=lambda s: (-s.size()[1], -s.size()[0], s.name)):
        w, h = skin.size()
        if x + w > width:
            x, y, shelf = 0, y + shelf, 0
        if y + h > height:
            raise ValueError("the sheet is full at " + skin.name)
        skin.u, skin.v = x, y
        x += w
        shelf = max(shelf, h)


FACE_LIGHT = {"top": 114, "north": 100, "west": 90, "east": 90, "south": 82, "bottom": 64}


def armour(faces, base, seed, only=None):
    """Every face of a box as shaded plate, each face a little lighter or darker by where it points."""
    for index, (face, v) in enumerate(sorted(faces.items())):
        if only is None or face in only:
            plate(v, mul(base, FACE_LIGHT[face]), seed * 7 + index)


def trim(v, colour, top=False, bottom=False, left=False, right=False):
    if top:
        v.hline(0, 0, v.w, colour)
    if bottom:
        v.hline(0, v.h - 1, v.w, mul(colour, 80))
    if left:
        v.vline(0, 0, v.h, colour)
    if right:
        v.vline(v.w - 1, 0, v.h, mul(colour, 80))


# ---------------------------------------------------------------------------------------------------------------
# Relic Bench: a real bench. Elements are (skin, from, to); front is north.
# ---------------------------------------------------------------------------------------------------------------
BENCH_SHEET = 64
BENCH_SKINS = {s.name: s for s in (
    Skin("slab", 16, 3, 16), Skin("apron", 14, 1, 14), Skin("leg", 3, 8, 3), Skin("foot", 4, 1, 4),
    Skin("bar", 8, 2, 1), Skin("bar_side", 1, 2, 8), Skin("cradle", 6, 1, 6), Skin("arm", 1, 3, 2),
    Skin("claw", 1, 1, 2), Skin("arm_back", 2, 3, 1), Skin("claw_back", 2, 1, 1), Skin("seat", 2, 1, 2),
    Skin("console", 4, 1, 3), Skin("stylus", 1, 2, 1),
)}
BENCH_ELEMENTS = [
    ("foot", (0, 0, 0)), ("foot", (12, 0, 0)), ("foot", (0, 0, 12)), ("foot", (12, 0, 12)),
    ("leg", (1, 1, 1)), ("leg", (12, 1, 1)), ("leg", (1, 1, 12)), ("leg", (12, 1, 12)),
    ("bar", (4, 4, 2)), ("bar", (4, 4, 13)), ("bar_side", (2, 4, 4)), ("bar_side", (13, 4, 4)),
    ("apron", (1, 9, 1)), ("slab", (0, 10, 0)),
    ("cradle", (5, 13, 5)), ("seat", (7, 14, 7)),
    ("arm", (4, 13, 7)), ("arm", (11, 13, 7)), ("claw", (5, 15, 7)), ("claw", (10, 15, 7)),
    ("arm_back", (7, 13, 11)), ("claw_back", (7, 15, 10)),
    ("console", (11, 13, 1)), ("stylus", (2, 13, 2)),
]


def paint_bench():
    img = Img(BENCH_SHEET, BENCH_SHEET)
    pack(BENCH_SKINS.values(), BENCH_SHEET, BENCH_SHEET)
    f = {name: skin.faces(img) for name, skin in BENCH_SKINS.items()}

    # slab: a dark work top inside a pale rim, etched lines running to the cradle, an amber slot in the front edge
    armour(f["slab"], K3, 1)
    top = f["slab"]["top"]
    top.frame(0, 0, 16, 16, P1)
    top.hline(0, 0, 16, P2)
    top.vline(0, 0, 16, P2)
    top.put(0, 0, P3)
    top.frame(1, 1, 14, 14, K1)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        rivet(top, x, y, P0)
    top.frame(4, 4, 8, 8, K1)            # the cradle's bay
    top.hline(1, 8, 3, C1)               # etched feeds, left and right, to the cradle arms
    top.hline(12, 8, 3, C1)
    top.put(3, 8, C2)
    top.put(12, 8, C2)
    top.vline(8, 12, 3, C1)
    top.vline(12, 4, 1, A1)
    for face in ("north", "south", "west", "east"):
        side = f["slab"][face]
        side.hline(0, 0, 16, P2 if face == "north" else P1)
        side.hline(0, 1, 16, mul(K3, FACE_LIGHT[face]))
        side.hline(0, 2, 16, mul(K1, FACE_LIGHT[face]))
        side.put(0, 0, P3)
        side.put(15, 0, P0)
    front = f["slab"]["north"]           # as seen from the front: the data slot sits under the console (left)
    front.hline(1, 1, 4, K0)
    front.hline(2, 1, 2, A3)
    front.put(1, 1, A1)
    front.hline(9, 1, 5, K1)
    front.put(10, 1, C1)
    front.put(12, 1, C1)
    f["slab"]["bottom"].frame(0, 0, 16, 16, K1)

    armour(f["apron"], K1, 2)
    armour(f["leg"], K3, 3)
    for face in ("north", "south", "west", "east"):
        leg = f["leg"][face]
        leg.vline(1, 0, 8, mul(K2, FACE_LIGHT[face]))    # a fluted leg: lit edge, dark flute, shaded edge
        leg.vline(0, 0, 8, mul(K5, FACE_LIGHT[face]))
        leg.hline(0, 0, 3, mul(P1, FACE_LIGHT[face]))    # pale collar under the slab
        leg.hline(0, 7, 3, mul(P0, FACE_LIGHT[face]))    # and above the foot
        leg.put(1, 3, C1)
        leg.put(1, 4, C2)
    armour(f["foot"], K4, 4)
    f["foot"]["top"].frame(0, 0, 4, 4, P0)
    for name in ("bar", "bar_side"):
        armour(f[name], K2, 5)
        for face in ("north", "south", "west", "east", "top"):
            bar = f[name][face]
            if bar.w >= 8:
                bar.hline(1, 0, bar.w - 2, mul(C1, 90))
                bar.put(bar.w // 2 - 1, 0, C2)
                bar.put(bar.w // 2, 0, C2)

    # cradle: a pale ring plate; arms of pale alloy holding crystal claws
    armour(f["cradle"], P1, 6)
    ring = f["cradle"]["top"]
    ring.frame(0, 0, 6, 6, P2)
    ring.put(0, 0, P3)
    ring.rect(1, 1, 4, 4, K1)
    ring.frame(1, 1, 4, 4, K3)
    for x, y in ((0, 0), (5, 0), (0, 5), (5, 5)):
        ring.put(x, y, A2)
    armour(f["seat"], V1, 7)
    seat = f["seat"]["top"]
    seat.put(0, 0, CW)
    seat.put(1, 0, C3)
    seat.put(0, 1, C3)
    seat.put(1, 1, V3)
    for name in ("arm", "arm_back"):
        armour(f[name], P1, 8)
        for face in ("north", "south", "west", "east"):
            arm = f[name][face]
            arm.hline(0, 0, arm.w, P3)
            arm.hline(0, arm.h - 1, arm.w, P0)
    for name in ("claw", "claw_back"):
        for face, v in f[name].items():
            v.rect(0, 0, v.w, v.h, C2 if face in ("north", "west", "top") else C1)
            v.put(0, 0, CW if face == "top" else C3)

    # console: a small raised reader with the amber data slot
    armour(f["console"], K4, 9)
    con = f["console"]["top"]
    con.frame(0, 0, 4, 3, P1)
    con.put(0, 0, P3)
    con.hline(1, 1, 2, A3)
    con.put(1, 1, A2)
    f["console"]["north"].hline(1, 0, 2, A2)
    armour(f["stylus"], P2, 10)
    f["stylus"]["top"].put(0, 0, A3)
    for face in ("north", "south", "west", "east"):
        f["stylus"][face].put(0, 0, A3)
        f["stylus"][face].put(0, 1, P1)
    return img


def bench_model():
    """The block model: one element per box, each face's UV cut from the sheet."""
    unit = 16.0 / BENCH_SHEET
    elements = []
    for name, (x, y, z) in BENCH_ELEMENTS:
        skin = BENCH_SKINS[name]
        rects = skin.rects()
        faces = {}
        for face, key in (("up", "top"), ("down", "bottom"), ("north", "north"), ("south", "south"),
                          ("west", "west"), ("east", "east")):
            if face == "down" and y > 0 and name not in ("slab", "apron", "bar", "bar_side", "claw", "claw_back"):
                continue    # a face that sits on another element is never seen
            u, v, w, h = rects[key]
            entry = {"uv": [u * unit, v * unit, (u + w) * unit, (v + h) * unit], "texture": "#bench"}
            if face == "down" and y == 0:
                entry["cullface"] = "down"
            faces[face] = entry
        elements.append({"from": [x, y, z], "to": [x + skin.dx, y + skin.dy, z + skin.dz], "faces": faces})
    return {
        "parent": "minecraft:block/block",
        "textures": {"bench": NS + ":block/relic_bench", "particle": NS + ":block/precursor_gate_frame"},
        "elements": elements,
    }


# ---------------------------------------------------------------------------------------------------------------
# The Warden Sentinel. Model space is Minecraft's: y grows downwards, the ground is y = 24, the front is -z.
# ---------------------------------------------------------------------------------------------------------------
WARDEN_SHEET = 128
QUARTER = 0.7854
WARDEN_SKINS = {name: Skin(name, *dims) for name, dims in {
    "pelvis": (12, 5, 7), "tabard": (5, 6, 1), "tasset": (2, 6, 6),
    "waist": (8, 5, 6), "cuirass": (18, 13, 10), "rib_r": (5, 9, 1), "rib_l": (5, 9, 1), "collar": (12, 2, 8),
    "pack": (8, 10, 2), "core": (4, 4, 2),
    "skull": (8, 9, 8), "mask": (6, 8, 1), "band": (10, 2, 10), "prong_mid": (2, 4, 1), "prong": (1, 3, 1),
    "prong_side": (1, 3, 2), "prong_back": (2, 3, 1), "cheek": (1, 5, 5),
    "pauldron": (6, 6, 8), "upper": (5, 8, 5), "forearm": (6, 8, 6), "hammer": (8, 7, 10), "pad": (6, 5, 1),
    "shield": (1, 14, 12), "boss": (1, 4, 4),
    "housing": (7, 7, 7), "capbox": (4, 2, 4), "barrel": (2, 8, 2), "clamp": (7, 1, 7),
    "plate": (9, 2, 10), "lip": (1, 3, 8),
    "halo_h": (22, 2, 1), "halo_v": (2, 18, 1), "halo2_h": (14, 2, 1), "halo2_v": (2, 10, 1),
    "thigh": (5, 8, 5), "knee": (6, 3, 2), "shin": (6, 7, 6), "foot": (7, 2, 8),
}.items()}

# (name, parent, pivot, rotation, [(skin, x, y, z), ...]); a parent is always listed before its children.
WARDEN_PARTS = [
    ("hips", None, (0, 7, 0), (0, 0, 0), [
        ("pelvis", -6, -4, -3.5), ("tabard", -2.5, -3, -4.5), ("tasset", -7.5, -3, -3), ("tasset", 5.5, -3, -3)]),
    ("torso", None, (0, 3, 0), (0, 0, 0), [
        ("waist", -4, -5, -3), ("cuirass", -9, -18, -5), ("rib_r", -8, -17, -6), ("rib_l", 3, -17, -6),
        ("collar", -6, -20, -4), ("pack", -4, -16, 5)]),
    ("core", "torso", (0, -11.5, -5.5), (0, 0, QUARTER), [("core", -2, -2, -1)]),
    ("head", "torso", (0, -20, 0), (0, 0, 0), [
        ("skull", -4, -9, -4), ("mask", -3, -8, -5), ("band", -5, -10, -5), ("prong_mid", -1, -14, -5),
        ("prong", -4, -13, -5), ("prong", 3, -13, -5), ("prong_side", -5, -13, -1), ("prong_side", 4, -13, -1),
        ("prong_back", -1, -13, 4), ("cheek", -5, -5, -3), ("cheek", 4, -5, -3)]),
    ("arm_right", "torso", (-11, -13, 0), (0, 0, 0), [("pauldron", -5, -4, -4), ("upper", -4, 2, -2.5)]),
    ("forearm_right", "arm_right", (-1.5, 10, 0), (0, 0, 0), [
        ("forearm", -3, 0, -3), ("hammer", -4, 8, -5), ("pad", -3, 9, -6), ("pad", -3, 9, 5),
        ("shield", -4, -3, -6), ("boss", -5, 2, -2)]),
    ("arm_left", "torso", (11, -13, 0), (0, 0, 0), [("pauldron", -1, -4, -4), ("upper", -1, 2, -2.5)]),
    ("cannon", "arm_left", (1.5, 10, 0), (-1.25, 0, 0), [("housing", -3.5, -1, -3.5), ("capbox", -2, -3, -2)]),
    ("barrels", "cannon", (0, 6, 0), (0, 0, 0), [
        ("barrel", -3, 0, -3), ("barrel", 1, 0, -3), ("barrel", -1, 0, 1), ("clamp", -3.5, 5, -3.5)]),
    ("plate_right", "torso", (-13, -22, 0), (0, 0, -0.3), [("plate", -5, -1, -5), ("lip", -5, -4, -4)]),
    ("plate_left", "torso", (13, -22, 0), (0, 0, 0.3), [("plate", -4, -1, -5), ("lip", 4, -4, -4)]),
    ("halo", "torso", (0, -17, 8.5), (0, 0, 0), [
        ("halo_h", -11, -11, -0.5), ("halo_h", -11, 9, -0.5), ("halo_v", -11, -9, -0.5), ("halo_v", 9, -9, -0.5)]),
    ("halo_inner", "halo", (0, 0, 1), (0, 0, QUARTER), [
        ("halo2_h", -7, -7, -0.5), ("halo2_h", -7, 5, -0.5), ("halo2_v", -7, -5, -0.5), ("halo2_v", 5, -5, -0.5)]),
    ("leg_right", None, (-4.5, 7, 0), (0, 0, 0), [
        ("thigh", -2.5, 0, -2.5), ("knee", -3, 6, -4), ("shin", -3, 8, -3), ("foot", -3.5, 15, -5)]),
    ("leg_left", None, (4.5, 7, 0), (0, 0, 0), [
        ("thigh", -2.5, 0, -2.5), ("knee", -3, 6, -4), ("shin", -3, 8, -3), ("foot", -3.5, 15, -5)]),
]

HULL = (40, 42, 58)        # the Warden's plate: near-black with a cold blue cast
HULL_DEEP = (24, 25, 36)   # the frame under the plates
IVORY = (198, 204, 212)    # pale alloy trim


def seam(v, y, colour=K0):
    v.hline(0, y, v.w, colour)


def glow_put(v, x, y, colour):
    v.put(x, y, colour, True)


def glow_rect(v, x, y, w, h, colour):
    v.rect(x, y, w, h, colour, True)


def paint_warden():
    img = Img(WARDEN_SHEET, WARDEN_SHEET)
    pack(WARDEN_SKINS.values(), WARDEN_SHEET, WARDEN_SHEET)
    f = {name: skin.faces(img) for name, skin in WARDEN_SKINS.items()}
    sides = ("north", "south", "west", "east")

    def lit(colour, face):
        return mul(colour, FACE_LIGHT[face])

    # --- cuirass: broad plates round an open chest; the core hangs in the cavity ---
    armour(f["cuirass"], HULL, 1)
    n = f["cuirass"]["north"]
    n.hline(0, 0, 18, IVORY)
    n.put(0, 0, P3)
    n.rect(6, 1, 6, 10, K0)                       # the cavity
    for y in range(1, 11):                        # ribbed walls catching the core's light
        tone = C1 if y % 2 else C0
        glow_put(n, 6, y, tone)
        glow_put(n, 11, y, tone)
    glow_rect(n, 7, 3, 4, 5, C0)
    glow_rect(n, 8, 4, 2, 3, C1)
    glow_put(n, 7, 1, C1)
    glow_put(n, 10, 1, C1)
    for x in (8, 9):                              # feed from the core down to the waist
        for y in (9, 10):
            glow_put(n, x, y, C2 if x == 8 else C1)
    seam(n, 11, K0)                               # abdomen plates under the cavity
    n.hline(1, 12, 16, lit(K5, "north"))
    n.rect(7, 11, 4, 2, IVORY)
    n.put(8, 12, A2)
    n.put(9, 12, A3)
    for x in (2, 15):
        rivet(n, x, 10, P0)
    s = f["cuirass"]["south"]
    s.hline(0, 0, 18, mul(IVORY, 80))
    for x in (4, 13):                             # shoulder blade plates
        s.vline(x, 2, 9, K0)
        s.vline(x + (1 if x == 4 else -1), 2, 9, lit(K5, "south"))
    seam(s, 11, K0)
    for face in ("west", "east"):
        side = f["cuirass"][face]
        side.hline(0, 0, 10, mul(IVORY, 88))
        for y in (4, 6, 8):                       # cooling slats
            side.hline(2, y, 6, K0)
            side.hline(2, y + 1, 6, lit(K5, face))
        glow_put(side, 4, 10, C1)
        glow_put(side, 5, 10, C2)
        seam(side, 11, K0)
    top = f["cuirass"]["top"]
    top.frame(0, 0, 18, 10, mul(IVORY, 92))
    top.rect(3, 1, 12, 8, lit(HULL_DEEP, "top"))

    # --- rib plates: pale-edged, with the core's light along their inner edge ---
    for name, inner in (("rib_r", 4), ("rib_l", 0)):
        armour(f[name], HULL, 2)
        r = f[name]["north"]
        r.hline(0, 0, 5, IVORY)
        outer = 4 - inner
        r.vline(outer, 0, 9, mul(IVORY, 84))
        r.put(outer, 0, P3)
        for y in range(1, 9):
            glow_put(r, inner, y, C3 if y in (4, 5) else C2)
        step = 1 if inner == 4 else -1
        for i, y in enumerate((2, 4, 6)):         # three raked rib lines
            for k in range(3):
                r.put(outer + step * (1 + k), y + (k // 2), K0)
                r.put(outer + step * (1 + k), y + 1 + (k // 2), lit(K5, "north"))
        r.put(inner - step, 8, A2)

    # --- waist: a banded bellows with a lit conduit ---
    for face, v in f["waist"].items():
        for y in range(v.h):
            for x in range(v.w):
                band = (HULL_DEEP, K3, K1, K3, HULL_DEEP)[y % 5] if face in sides else HULL_DEEP
                v.put(x, y, mul(band, FACE_LIGHT[face] + (6 if x in (1, 2) else 0)))
    w = f["waist"]["north"]
    for y in range(5):
        glow_put(w, 3, y, C2 if y % 2 == 0 else C1)
        glow_put(w, 4, y, C1 if y % 2 == 0 else C0)
    b = f["waist"]["south"]
    b.vline(3, 0, 5, P0)
    b.vline(4, 0, 5, mul(P0, 70))

    # --- pelvis, tabard, tassets ---
    armour(f["pelvis"], HULL, 3)
    for face in sides:
        v = f["pelvis"][face]
        v.hline(0, 0, v.w, lit(IVORY, face))
        v.hline(0, 1, v.w, lit(P0, face))
        seam(v, 3, K0)
    for x in (1, 10):
        f["pelvis"]["north"].put(x, 2, A2)
    armour(f["tabard"], IVORY, 4)
    t = f["tabard"]["north"]
    t.frame(0, 0, 5, 6, P3)
    t.hline(0, 5, 5, P0)
    t.vline(4, 1, 5, P0)
    t.put(2, 1, A3)                               # an amber lattice mark
    t.put(1, 2, A2)
    t.put(3, 2, A2)
    t.put(2, 3, A1)
    glow_put(t, 2, 2, C3)
    t.put(2, 4, K3)
    armour(f["tasset"], HULL, 5)
    for face in ("west", "east", "north", "south"):
        v = f["tasset"][face]
        v.hline(0, v.h - 1, v.w, lit(IVORY, face))
        v.hline(0, 0, v.w, lit(K5, face))
        if v.w >= 6:
            v.put(1, 2, A2)
            seam(v, 3, K0)

    # --- collar and back pack ---
    armour(f["collar"], IVORY, 6)
    for face in sides:
        f["collar"][face].hline(0, 1, f["collar"][face].w, lit(P0, face))
    f["collar"]["top"].rect(2, 1, 8, 6, lit(HULL_DEEP, "top"))
    armour(f["pack"], HULL_DEEP, 7)
    p = f["pack"]["south"]
    p.frame(0, 0, 8, 10, mul(IVORY, 80))
    for x in (2, 5):                              # two exhaust stacks
        p.vline(x, 2, 6, K0)
        for y in range(2, 8):
            glow_put(p, x, y, C2 if y in (3, 4) else (C1 if y < 6 else C0))
    p.put(3, 8, A2)
    p.put(4, 8, A1)

    # --- core: all light ---
    for face, v in f["core"].items():
        glow_rect(v, 0, 0, v.w, v.h, C2)
    c = f["core"]["north"]
    glow_rect(c, 0, 0, 4, 4, C3)
    glow_rect(c, 1, 1, 2, 2, CW)
    glow_put(c, 0, 0, CW)
    glow_put(c, 3, 3, C2)
    glow_put(c, 3, 0, C2)
    glow_put(c, 0, 3, C2)

    # --- head: a dark helm behind a pale mask, under a crown ---
    armour(f["skull"], HULL, 8)
    for face in ("west", "east"):
        v = f["skull"][face]
        seam(v, 6, K0)
        v.rect(3, 2, 3, 3, K0)                    # ear vent
        glow_put(v, 4, 3, C2)
        v.hline(0, 8, 8, lit(P0, face))
    sk = f["skull"]["south"]
    sk.vline(3, 1, 7, K0)
    sk.vline(4, 1, 7, lit(K5, "south"))
    glow_put(sk, 1, 6, C1)
    glow_put(sk, 6, 6, C1)
    f["skull"]["north"].rect(1, 1, 6, 8, K0)
    armour(f["mask"], IVORY, 9)
    m = f["mask"]["north"]
    m.hline(0, 0, 6, P3)
    m.vline(0, 0, 8, P3)
    m.vline(5, 1, 7, P0)
    for y in range(1, 8):                         # centre seam
        m.put(2, y, mul(IVORY, 108))
        m.put(3, y, P0)
    for x, y in ((0, 2), (1, 3)):                 # two slanted eyes, lit
        glow_put(m, x, y, C3)
        glow_put(m, 5 - x, y, C3)
    glow_put(m, 1, 2, CW)
    glow_put(m, 4, 2, CW)
    m.put(0, 3, K0)
    m.put(5, 3, K0)
    m.put(2, 3, K1)
    m.put(3, 3, K1)
    for y in (5, 6):                              # breather grille
        for x in (1, 4):
            m.put(x, y, K1)
    m.hline(1, 7, 4, P0)
    m.put(2, 7, K3)
    m.put(3, 7, K3)
    armour(f["band"], IVORY, 10)
    for face in sides:
        v = f["band"][face]
        v.hline(0, 0, 10, lit(P3, face))
        v.hline(0, 1, 10, lit(P0, face))
        v.put(4, 1, A2)
        v.put(5, 1, A3)
        v.put(0, 1, A1)
        v.put(9, 1, A1)
    f["band"]["top"].rect(1, 1, 8, 8, lit(HULL_DEEP, "top"))
    for name in ("prong_mid", "prong", "prong_side", "prong_back"):
        armour(f[name], IVORY, 11)
        for face in sides:
            v = f[name][face]
            v.hline(0, 0, v.w, P3)
            v.hline(0, v.h - 1, v.w, lit(P0, face))
    pm = f["prong_mid"]["north"]
    glow_put(pm, 0, 2, C3)
    glow_put(pm, 1, 2, C2)
    armour(f["cheek"], HULL, 12)
    for face in ("west", "east"):
        v = f["cheek"][face]
        v.hline(0, 4, 5, lit(IVORY, face))
        v.vline(4 if face == "west" else 0, 0, 5, lit(IVORY, face))

    # --- arms ---
    armour(f["pauldron"], HULL, 13)
    for face in sides:
        v = f["pauldron"][face]
        v.hline(0, 5, v.w, lit(IVORY, face))
        v.hline(0, 4, v.w, lit(P0, face))
        seam(v, 2, K0)
        v.hline(0, 3, v.w, lit(K5, face))
    for face in ("west", "east"):
        v = f["pauldron"][face]
        for x, y in ((2, 1), (3, 0), (4, 0), (5, 1)):   # a lit chevron on the outer face
            glow_put(v, x, y, C2)
        v.put(1, 4, A2)
        v.put(6, 4, A2)
    pt = f["pauldron"]["top"]
    pt.frame(0, 0, 6, 8, lit(K5, "top"))
    pt.rect(2, 2, 2, 4, lit(IVORY, "top"))
    for name, seed in (("upper", 14), ("thigh", 15)):
        for face, v in f[name].items():
            plate(v, lit(HULL_DEEP, face), seed)
        for face in sides:
            v = f[name][face]
            v.vline(1, 0, v.h, lit(P0, face))     # piston rods in a dark frame
            v.vline(3, 0, v.h, lit(mul(P0, 78), face))
            v.hline(0, v.h - 2, v.w, lit(K5, face))
            glow_put(v, 2, v.h - 2, C2)
            v.hline(0, 2, v.w, K0)
    armour(f["forearm"], HULL, 16)
    for face in sides:
        v = f["forearm"][face]
        v.hline(0, 0, 6, lit(IVORY, face))
        v.hline(0, 7, 6, lit(P0, face))
        seam(v, 3, K0)
        v.hline(0, 4, 6, lit(K5, face))
    # the hammer: a block framed in pale alloy, charged along its flanks
    armour(f["hammer"], HULL, 17)
    for face, v in f["hammer"].items():
        v.frame(0, 0, v.w, v.h, lit(IVORY, face))
        v.hline(0, v.h - 1, v.w, lit(P0, face))
        v.vline(v.w - 1, 0, v.h, lit(P0, face))
        v.frame(1, 1, v.w - 2, v.h - 2, K0)
    for face in ("west", "east"):
        v = f["hammer"][face]
        for x in range(2, 8):
            glow_put(v, x, 3, C2 if x % 3 else C3)
        glow_put(v, 2, 2, C1)
        glow_put(v, 7, 4, C1)
        v.put(3, 5, A2)                           # hazard ticks
        v.put(5, 5, A2)
        v.put(7, 5, A2)
    hb = f["hammer"]["bottom"]
    for x, y in ((2, 2), (5, 2), (2, 7), (5, 7)):
        rivet(hb, x, y, P0)
    armour(f["pad"], IVORY, 18)
    for face in ("north", "south"):
        v = f["pad"][face]
        v.frame(0, 0, 6, 5, P3 if face == "north" else P1)
        v.rect(1, 1, 4, 3, P0)
        for x in (1, 3):                          # a struck, cross-cut face round a charged stud
            v.put(x, 1, P1)
            v.put(x + 1, 3, P1)
        glow_put(v, 2, 2, C3)
        glow_put(v, 3, 2, C2)
    # the shield: outer face west, a pale rim and the lattice mark alight
    armour(f["shield"], HULL, 19)
    sh = f["shield"]["west"]
    sh.frame(0, 0, 12, 14, IVORY)
    sh.hline(0, 13, 12, P0)
    sh.vline(11, 0, 14, P0)
    sh.put(0, 0, P3)
    sh.frame(1, 1, 10, 12, K0)
    mark = ["  .##.  ", " .#..#. ", ".#.##.#.", "#.#..#.#", "#.#..#.#", ".#.##.#.", " .#..#. ", "  .##.  "]
    for j, row in enumerate(mark):
        for i, char in enumerate(row):
            if char == "#":
                glow_put(sh, 2 + i, 3 + j, C3 if (i + j) % 3 == 0 else C2)
            elif char == ".":
                sh.put(2 + i, 3 + j, C0)
    for x, y in ((2, 2), (9, 2), (2, 11), (9, 11)):
        sh.put(x, y, A2)
    inner = f["shield"]["east"]
    inner.frame(0, 0, 12, 14, lit(K5, "east"))
    inner.hline(1, 4, 10, K0)
    inner.hline(1, 9, 10, K0)
    for face in ("north", "south", "top", "bottom"):
        v = f["shield"][face]
        v.rect(0, 0, v.w, v.h, lit(IVORY, face))
    armour(f["boss"], IVORY, 20)
    bo = f["boss"]["west"]
    bo.frame(0, 0, 4, 4, P3)
    glow_rect(bo, 1, 1, 2, 2, C3)
    glow_put(bo, 1, 1, CW)
    # the arc cannon: housing with capacitor windows, three ringed barrels, a pale clamp
    armour(f["housing"], HULL, 21)
    for face in sides:
        v = f["housing"][face]
        v.hline(0, 0, 7, lit(IVORY, face))
        v.hline(0, 6, 7, lit(P0, face))
        v.rect(1, 2, 5, 3, K0)
        for x in (1, 3, 5):
            glow_put(v, x, 2, C2)
            glow_put(v, x, 3, C3)
            glow_put(v, x, 4, C1)
    f["housing"]["north"].put(3, 1, A3)
    hbot = f["housing"]["bottom"]
    hbot.rect(1, 1, 5, 5, K0)
    armour(f["capbox"], IVORY, 22)
    f["capbox"]["top"].rect(1, 1, 2, 2, A2)
    for face, v in f["barrel"].items():
        if face in sides:
            for y in range(8):
                tone = (P1, IVORY, K3, C1, C2, K3, IVORY, P0)[y]
                for x in range(2):
                    v.put(x, y, mul(tone, FACE_LIGHT[face] - 12 * x), tone in (C1, C2))
        elif face == "bottom":                    # the muzzle
            glow_rect(v, 0, 0, 2, 2, C3)
            glow_put(v, 0, 0, CW)
        else:
            v.rect(0, 0, 2, 2, K2)
    armour(f["clamp"], IVORY, 23)
    cb = f["clamp"]["bottom"]
    cb.rect(1, 1, 5, 5, K1)
    glow_rect(cb, 3, 3, 1, 1, C2)

    # --- floating plates: armour above, lift cells alight below ---
    armour(f["plate"], HULL, 24)
    pl = f["plate"]["top"]
    pl.frame(0, 0, 9, 10, IVORY)
    pl.hline(0, 9, 9, P0)
    pl.vline(8, 0, 10, P0)
    pl.put(0, 0, P3)
    for i, y in enumerate((2, 4, 6)):             # chevrons pointing out along the plate
        for x in range(2, 7):
            glow_put(pl, x, y + (1 if x in (2, 6) else 0), C2 if i == 1 else C1)
    pb = f["plate"]["bottom"]
    pb.rect(0, 0, 9, 10, K0)
    for y in range(1, 9, 2):
        for x in range(1, 8, 2):
            glow_put(pb, x, y, C3 if (x + y) % 4 == 0 else C2)
    for face in sides:
        v = f["plate"][face]
        v.hline(0, 0, v.w, lit(IVORY, face))
        v.hline(0, 1, v.w, lit(P0, face))
        glow_put(v, v.w // 2, 1, C2)
    armour(f["lip"], IVORY, 25)
    for face in ("west", "east"):
        v = f["lip"][face]
        v.hline(0, 0, 8, P3)
        v.hline(1, 2, 6, P0)
        v.put(0, 0, CLEAR)                        # clipped corners (the texture is cut out)
        v.put(7, 0, CLEAR)

    # --- halo: an outer ring of pale alloy with a lit inlay, an inner ring of light ---
    for name in ("halo_h", "halo_v"):
        armour(f[name], IVORY, 26)
        for face in ("north", "south"):
            v = f[name][face]
            long_side = max(v.w, v.h)
            for i in range(2, long_side - 2):
                tone = C3 if i % 4 == 1 else C2
                if v.w > v.h:
                    glow_put(v, i, 0 if face == "south" else 1, tone)
                else:
                    glow_put(v, 1 if face == "north" else 0, i, tone)
            mid = long_side // 2
            for i in (mid - 1, mid):
                if v.w > v.h:
                    v.rect(i, 0, 1, 2, A3 if i == mid else A2)
                else:
                    v.rect(0, i, 2, 1, A3 if i == mid else A2)
    for name in ("halo2_h", "halo2_v"):
        for face, v in f[name].items():
            for y in range(v.h):
                for x in range(v.w):
                    along = x if v.w > v.h else y
                    tone = (C2, C3, V3, V2)[(along // 2) % 4]
                    glow_put(v, x, y, tone)
            if face in ("north", "south"):
                glow_put(v, v.w // 2, v.h // 2, CW)

    # --- legs ---
    armour(f["knee"], IVORY, 27)
    k = f["knee"]["north"]
    k.frame(0, 0, 6, 3, P3)
    k.hline(0, 2, 6, P0)
    k.put(2, 1, A2)
    k.put(3, 1, A3)
    armour(f["shin"], HULL, 28)
    for face in sides:
        v = f["shin"][face]
        v.hline(0, 0, 6, lit(IVORY, face))
        v.hline(0, 6, 6, lit(P0, face))
        seam(v, 4, K0)
    sn = f["shin"]["north"]
    for y in (1, 2, 3):
        glow_put(sn, 2, y, C2)
        glow_put(sn, 3, y, C1)
    armour(f["foot"], HULL_DEEP, 29)
    for face in sides:
        v = f["foot"][face]
        v.hline(0, 1, v.w, lit(K0, face))
        v.hline(0, 0, v.w, lit(K5, face))
    f["foot"]["north"].rect(0, 0, 7, 2, IVORY)    # toe cap
    f["foot"]["north"].hline(0, 1, 7, P0)
    ft = f["foot"]["top"]
    ft.rect(0, 5, 7, 3, lit(IVORY, "top"))        # the cap wraps over the toe (front is the bottom rows)
    ft.hline(0, 4, 7, K0)
    return img


def fnum(value):
    text = ("%.4f" % value).rstrip("0").rstrip(".")
    return ("0" if text in ("-0", "") else text) + "F"


def warden_java():
    """The cube list of WardenModel.createBodyLayer, generated so the texture offsets always match."""
    lines = []
    for name, parent, pivot, rot, cubes in WARDEN_PARTS:
        var = "".join(w.capitalize() if i else w for i, w in enumerate(name.split("_")))
        owner = "root" if parent is None else "".join(
            w.capitalize() if i else w for i, w in enumerate(parent.split("_")))
        has_children = any(p[1] == name for p in WARDEN_PARTS)
        head = ("PartDefinition %s = " % var if has_children else "") + '%s.addOrReplaceChild("%s", CubeListBuilder.create()' % (owner, name)
        lines.append("        " + head)
        for index, (skin_name, x, y, z) in enumerate(cubes):
            skin = WARDEN_SKINS[skin_name]
            lines.append("                .texOffs(%d, %d).addBox(%s, %s, %s, %s, %s, %s)%s" % (
                skin.u, skin.v, fnum(x), fnum(y), fnum(z), fnum(skin.dx), fnum(skin.dy), fnum(skin.dz),
                "," if index == len(cubes) - 1 else ""))
        if any(rot):
            pose = "PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s)" % tuple(fnum(n) for n in pivot + rot)
        else:
            pose = "PartPose.offset(%s, %s, %s)" % tuple(fnum(n) for n in pivot)
        lines.append("                %s);" % pose)
    lines.append("        return LayerDefinition.create(mesh, %d, %d);" % (WARDEN_SHEET, WARDEN_SHEET))
    return "\n".join(lines) + "\n"


# ---------------------------------------------------------------------------------------------------------------
# Block models, block states and item files.
# ---------------------------------------------------------------------------------------------------------------
def cube(start, end, textures, skip=()):
    """One element with default UVs; a face on the block's boundary is culled by its neighbour."""
    faces = {}
    for face, axis, positive in (("down", 1, False), ("up", 1, True), ("north", 2, False), ("south", 2, True),
                                 ("west", 0, False), ("east", 0, True)):
        if face in skip:
            continue
        entry = {"texture": "#" + textures[face]}
        if (end[axis] == 16 and positive) or (start[axis] == 0 and not positive):
            entry["cullface"] = face
        faces[face] = entry
    return {"from": list(start), "to": list(end), "faces": faces}


def gate_elements(textures, bosses):
    """The gate blocks' shape: a body set one pixel back, twelve edge beams, and raised plates."""
    out = [cube((1, 1, 1), (15, 15, 15), textures)]
    for a in (0, 14):
        for b in (0, 14):
            out.append(cube((0, a, b), (16, a + 2, b + 2), textures))
            out.append(cube((a, 2, b), (a + 2, 14, b + 2), textures, skip=("up", "down")))
            out.append(cube((a, b, 2), (a + 2, b + 2, 14), textures, skip=("north", "south")))
    hidden = {"north": "south", "south": "north", "west": "east", "east": "west", "up": "down", "down": "up"}
    for face, (start, end) in bosses.items():
        out.append(cube(start, end, textures, skip=(hidden[face],)))
    return out


FRAME_BOSSES = {
    "north": ((5, 5, 0), (11, 11, 1)), "south": ((5, 5, 15), (11, 11, 16)),
    "west": ((0, 5, 5), (1, 11, 11)), "east": ((15, 5, 5), (16, 11, 11)),
    "down": ((5, 0, 5), (11, 1, 11)), "up": ((5, 15, 5), (11, 16, 11)),
}
CORE_BOSSES = {
    "north": ((4, 3, 0), (12, 13, 1)), "south": ((4, 3, 15), (12, 13, 16)),
    "west": ((0, 5, 5), (1, 11, 11)), "east": ((15, 5, 5), (16, 11, 11)),
    "up": ((2, 15, 5), (14, 16, 11)), "down": ((5, 0, 5), (11, 1, 11)),
}
ALL_FACES = ("down", "up", "north", "south", "west", "east")


def gate_frame_model():
    return {
        "parent": "minecraft:block/block",
        "textures": {"all": NS + ":block/precursor_gate_frame", "particle": NS + ":block/precursor_gate_frame"},
        "elements": gate_elements({face: "all" for face in ALL_FACES}, FRAME_BOSSES),
    }


def gate_core_model(is_open):
    suffix = "_open" if is_open else ""
    names = {"down": "side", "up": "top", "north": "front", "south": "front", "west": "side", "east": "side"}
    return {
        "parent": "minecraft:block/block",
        "textures": {
            "front": NS + ":block/precursor_gate_core_front" + suffix,
            "top": NS + ":block/precursor_gate_core_top" + suffix,
            "side": NS + ":block/precursor_gate_frame",
            "particle": NS + ":block/precursor_gate_frame",
        },
        "elements": gate_elements(names, CORE_BOSSES),
    }


FACING = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def turned(model, y):
    return {"model": model, "y": y} if y else {"model": model}


def json_files():
    out = {}

    def put(path, value):
        out[path] = (json.dumps(value, indent=2) + "\n").encode("utf-8")

    put("models/block/precursor_gate_frame.json", gate_frame_model())
    put("models/block/precursor_gate_core.json", gate_core_model(False))
    put("models/block/precursor_gate_core_open.json", gate_core_model(True))
    put("models/block/relic_bench.json", bench_model())
    put("blockstates/precursor_gate_frame.json",
        {"variants": {"": {"model": NS + ":block/precursor_gate_frame"}}})
    put("blockstates/precursor_gate_core.json", {"variants": {
        "facing=%s,open=%s" % (facing, "true" if is_open else "false"):
            turned(NS + ":block/precursor_gate_core" + ("_open" if is_open else ""), y)
        for facing, y in FACING for is_open in (False, True)}})
    put("blockstates/relic_bench.json", {"variants": {
        "facing=" + facing: turned(NS + ":block/relic_bench", y) for facing, y in FACING}})
    # Items: an item definition (1.21.4 and newer) plus the item model older lines read directly.
    for block in ("precursor_gate_frame", "precursor_gate_core", "relic_bench"):
        put("items/%s.json" % block, {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, block)}})
        put("models/item/%s.json" % block, {"parent": "%s:block/%s" % (NS, block)})
    for name in ITEM_NAMES:
        put("items/%s.json" % name, {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, name)}})
        put("models/item/%s.json" % name,
            {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (NS, name)}})
    return out


def texture_files():
    out = {}
    out["textures/block/precursor_gate_frame.png"] = gate_frame().png()
    for is_open in (False, True):
        suffix = "_open" if is_open else ""
        out["textures/block/precursor_gate_core_front%s.png" % suffix] = gate_core_front(is_open).png()
        out["textures/block/precursor_gate_core_top%s.png" % suffix] = gate_core_top(is_open).png()
    out["textures/block/precursor_gate_veil.png"] = gate_veil().png()
    out["textures/block/precursor_gate_veil.png.mcmeta"] = (
        json.dumps({"animation": {"frametime": 3, "interpolate": True}}, indent=2) + "\n").encode("utf-8")
    out["textures/block/relic_bench.png"] = paint_bench().png()
    for tier in range(1, 6):
        out["textures/item/expedition_key_%d.png" % tier] = expedition_key(tier).png()
    for name, rows in ITEM_GRIDS.items():
        out["textures/item/%s.png" % name] = item(rows).png()
    out["textures/item/warden_sentinel_spawn_egg.png"] = item(EGG, EGG_PALETTE, outline=False).png()
    warden = paint_warden()
    out["textures/entity/warden_sentinel.png"] = warden.png()
    out["textures/entity/warden_sentinel_glow.png"] = warden.png(glow_only=True)
    return out


BEGIN, END = "        // gen:begin (tools/gen_sealed_site_art.py)\n", "        // gen:end\n"


def model_source():
    """WardenModel.java with its cube list replaced; None when the file or its markers are missing."""
    if not MODEL_JAVA.is_file():
        return None, None
    text = MODEL_JAVA.read_text(encoding="utf-8")
    if BEGIN not in text or END not in text:
        return text, None
    head, rest = text.split(BEGIN, 1)
    tail = rest.split(END, 1)[1]
    return text, head + BEGIN + warden_java() + END + tail


def main(argv):
    check = "--check" in argv
    files = texture_files()
    files.update(json_files())
    stale = []
    for name in sorted(files):
        path = ASSETS / name
        if check:
            same = (block_png.matches(path, files[name]) if block_png.is_block(path)
                    else path.is_file() and path.read_bytes() == files[name])
            if not same:
                stale.append(str(path.relative_to(ROOT)))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            if block_png.is_block(path):
                block_png.write(path, files[name])
            else:
                path.write_bytes(files[name])
    current, wanted = model_source()
    if wanted is None:
        stale.append(str(MODEL_JAVA.relative_to(ROOT)) + " (missing, or without its gen:begin / gen:end markers)")
    elif current != wanted:
        if check:
            stale.append(str(MODEL_JAVA.relative_to(ROOT)))
        else:
            MODEL_JAVA.write_text(wanted, encoding="utf-8", newline="\n")
    if stale:
        print("stale or missing sealed-site art (run tools/gen_sealed_site_art.py):")
        for path in stale:
            print("  " + path)
        return 1
    print(("checked " if check else "wrote ") + str(len(files) + 1) + " sealed-site art files")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
