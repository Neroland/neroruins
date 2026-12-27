"""Authoring script for the sealed site: the rooms behind a Precursor Gate and their loot tables.

Writes tools/templates/sealed_site.json and the sealed_site_* and warden_sentinel loot tables, with their 26.3 forms.

Run from the repository root: python3 tools/sealed_site_layout.py (--check reports drift and writes nothing).
Then regenerate the structure NBT with tools/build_templates.py.

Contract with the engine that builds a site (tested in tools/test_sealed_site.py):
* rooms stand 16 apart and share walls; a normal room is 17 x 9 x 17, the boss room 33 x 12 x 33 (two by two);
* templates have no doorways. The engine carves them three wide and two high at the middle of a 16-block wall, so the
  middle five columns of every wall section stay plain shell and the five by three floor in front of them stays clear;
* the outer layer is unbreakable, whatever a player brings;
* a normal room may be turned; its lock is at x 8, z 8, from where PuzzleUnlock reaches all four of its walls.
"""
import json
import sys
from pathlib import Path

from lattice_temple_layout import A, C, F, G, GRATE, L, boxes

ROOT = Path(__file__).resolve().parent.parent
SPEC = ROOT / "tools" / "templates" / "sealed_site.json"
DATA = ROOT / "common" / "src" / "main" / "resources" / "data" / "neroruins"
DATA_263 = ROOT / "common" / "src" / "main" / "resources-26.3" / "data" / "neroruins"

NS = "neroruins:"
RL = NS + "reinforced_latticework"
RF = NS + "reinforced_lattice_floor"
RH = NS + "reinforced_survey_hull"
RR = NS + "reinforced_rusted_survey_hull"
HULL = NS + "survey_hull"
RUST = NS + "rusted_survey_hull"
FRAME = NS + "precursor_gate_frame"
STRUCTURE = NS + "sealed_site"
SPAWN_TABLE = NS + "lattice_temple"
TIERS = range(1, 6)

FACINGS = ("north", "east", "south", "west")


def fixture(name, **properties):
    return {"id": NS + name, "properties": {k: str(v).lower() for k, v in properties.items()}}


def rune(index, glyph):
    """A glowing glyph tile. A clue stone rather than glyph stone, because a floor tile must be unbreakable."""
    return fixture("glyph_clue", index=index % 4, glyph=glyph % 16)


class Room:
    """A block map with the site's shell already built; spec() merges it into fills."""

    def __init__(self, name, size=(17, 9, 17)):
        self.name = name
        self.size = size
        self.vaults = []
        self.spawners = []
        self.containers = []
        self.cells = {}
        w, h, d = size
        self.box((0, 0, 0), (w - 1, h - 1, d - 1), RL)
        self.box((1, 0, 1), (w - 2, 0, d - 2), RF)
        self.box((1, 1, 1), (w - 2, h - 2, d - 2), A)

    def set(self, x, y, z, block):
        assert all(0 <= n < limit for n, limit in zip((x, y, z), self.size)), (self.name, x, y, z)
        self.cells[(x, y, z)] = block

    def box(self, a, b, block):
        for x in range(a[0], b[0] + 1):
            for y in range(a[1], b[1] + 1):
                for z in range(a[2], b[2] + 1):
                    self.set(x, y, z, block)

    def turned(self, x, z, quarter):
        for _ in range(quarter):
            x, z = self.size[0] - 1 - z, x
        return x, z

    def around(self, x, y, z, block, quarters=range(4)):
        """Sets a cell and its quarter-turn copies about the room's middle."""
        for quarter in quarters:
            tx, tz = self.turned(x, z, quarter)
            self.set(tx, y, tz, block)

    def column(self, x, z, blocks, y=1, quarters=range(4)):
        """Stacks blocks upward from y, at the cell and its quarter-turn copies."""
        for offset, block in enumerate(blocks):
            self.around(x, y + offset, z, block, quarters)

    def vault(self, pos, table, puzzle):
        self.vaults.append({"pos": list(pos), "loot_table": NS + "chests/" + table, "structure": STRUCTURE,
                            "puzzle": puzzle})

    def spawner(self, *pos):
        self.spawners.append({"pos": list(pos), "table": SPAWN_TABLE, "tier": 1})

    def chest(self, pos, table):
        self.containers.append({"pos": list(pos), "loot_table": NS + "chests/" + table})

    def gate(self, x, z, is_open):
        """A gate ring in the plane z: five by five, its bottom course set into the floor around the core."""
        for dx in range(-2, 3):
            for y in range(5):
                if abs(dx) == 2 or y in (0, 4):
                    self.set(x + dx, y, z, FRAME)
        self.set(x, 0, z, fixture("precursor_gate_core", facing="north", open=is_open))

    def spec(self):
        by_block = {}
        for pos, block in self.cells.items():
            key = json.dumps(block, sort_keys=True)
            by_block.setdefault(key, set()).add(pos)
        fills = [{"from": list(a), "to": list(b), "block": json.loads(key)}
                 for key in sorted(by_block) for a, b in boxes(by_block[key])]
        out = {"name": self.name, "size": list(self.size), "fills": fills}
        for key in ("vaults", "spawners", "containers"):
            if getattr(self, key):
                out[key] = getattr(self, key)
        return out


# ---------------------------------------------------------------- shared dressing

def shell(room, floor, belt, seed, runes=True):
    """Dresses a normal room's shell: hull corner posts, a belt above the doors, a floor inlay and a ribbed roof.

    floor(dx, dz) picks a floor tile from the distances to the middle, or None for the plain floor."""
    for x in (0, 16):
        for z in (0, 16):
            room.box((x, 0, z), (x, 8, z), RH)
    for i in range(1, 16):
        room.around(i, 5, 0, belt[i % len(belt)])
        room.around(i, 7, 0, RF)
    for x in range(1, 16):
        for z in range(1, 16):
            tile = floor(abs(x - 8), abs(z - 8))
            if tile:
                room.set(x, 0, z, tile)
            if x in (4, 12) or z in (4, 12):
                room.set(x, 8, z, RH if x in (4, 12) and z in (4, 12) else RF)
    if runes:
        # Glowing tiles down each lane from the door, so every way out reads from across the room.
        for quarter in range(4):
            for index, (x, z) in enumerate(((6, 1), (10, 1), (8, 3), (8, 6))):
                room.around(x, 0, z, rune(index, seed + quarter + index * 4), [quarter])


def ribs(room, crystals=True):
    """Lattice beams under the roof, crossing at crystal bosses."""
    for i in range(1, 16):
        if i % 8 != 0:
            room.around(i, 7, 5, L)
    if crystals:
        room.column(5, 5, [C], y=6)


def post(glyph, height=7, light=2):
    """A lattice pillar with a crystal at eye height and a glyph below it."""
    blocks = [L] * height
    blocks[light - 1] = C
    if light + 1 < height:
        blocks[light + 1] = G(glyph)
    return blocks


def wreck(room, x, z, quarter=0, scale=1):
    """A toppled survey instrument: a hull carcass with rust and a dead panel."""
    parts = [(0, 1, 0, HULL), (1, 1, 0, RUST), (0, 2, 0, RUST)]
    if scale > 1:
        parts += [(0, 1, 1, HULL), (1, 1, 1, HULL), (1, 2, 1, RUST), (0, 3, 0, HULL)]
    for dx, y, dz, block in parts:
        room.around(x + dx, y, z + dz, block, [quarter])


# ---------------------------------------------------------------- rooms

def entry():
    room = Room("sealed_site_entry")
    shell(room, lambda dx, dz: RH if max(dx, dz) == 5 else RL if max(dx, dz) < 3 else None, (RL, RL, RH), 0)
    ribs(room)
    room.gate(8, 8, True)
    # Buttresses hold the ring; crystals in them light the threshold.
    for x in (5, 11):
        room.box((x, 1, 8), (x, 3, 8), L)
        room.set(x, 2, 8, C)
    for x in (6, 10):
        room.set(x, 5, 8, L)
    for x in (7, 8, 9):
        room.set(x, 5, 8, G(x))
    room.set(8, 6, 8, C)
    room.column(3, 3, post(1))
    room.column(4, 5, [L, C])
    room.column(1, 1, [L] * 7)
    room.column(1, 4, [L, C, L])
    return room


def guard_a():
    room = Room("sealed_site_guard_a")
    shell(room, lambda dx, dz: RH if dx == dz else RL if dx + dz == 7 else None, (RL, RH), 3)
    ribs(room)
    room.spawner(4, 1, 4)
    room.spawner(12, 1, 12)
    # A crystal obelisk in the middle and four broken corner walls to fight around.
    room.set(8, 1, 8, L)
    room.set(8, 2, 8, C)
    room.set(8, 3, 8, G(6))
    room.set(8, 4, 8, C)
    for x, z, height in ((6, 5, 2), (5, 5, 3), (5, 6, 1)):
        room.column(x, z, [L] * height)
    room.column(5, 5, [C], y=2)
    for quarter in (1, 3):
        room.column(3, 3, post(9), quarters=[quarter])
        wreck(room, 1, 3, quarter)
    for quarter in (0, 2):
        room.column(1, 1, [L, C, L, L], quarters=[quarter])
        room.column(2, 4, [L, L], quarters=[quarter])
    room.column(1, 5, [L, C, L])
    return room


def guard_b():
    room = Room("sealed_site_guard_b")
    shell(room, lambda dx, dz: RH if max(dx, dz) == 4 else None, (RH, RL, RL, RL), 6)
    ribs(room)
    for pos in ((4, 1, 4), (12, 1, 4), (4, 1, 12)):
        room.spawner(*pos)
    # The short way between two doors is over a live deck; the long way round it is safe.
    for x in range(5, 12):
        for z in range(5, 12):
            corner = abs(x - 8) == 3 and abs(z - 8) == 3
            if not corner:
                room.set(x, 1, z, GRATE if (x + z) % 2 == 0 else F)
    room.column(5, 5, [L, C, L, G(4), L, L])
    room.column(7, 7, [C], y=1)
    room.set(8, 1, 8, L)
    room.box((8, 2, 8), (8, 3, 8), L)
    room.set(8, 3, 8, C)
    room.column(1, 1, [HULL, RUST, HULL])
    room.column(1, 4, [L, C, L])
    room.column(2, 1, [RUST], quarters=[0, 2, 3])
    room.column(13, 13, post(12), quarters=[0])
    return room


def guard_c():
    room = Room("sealed_site_guard_c")
    shell(room, lambda dx, dz: RL if dx == 3 else RH if dx < 3 and dz % 4 == 0 else None, (RL, RL, RH, RH), 9)
    ribs(room, crystals=False)
    for pos in ((8, 1, 8), (3, 1, 13), (13, 1, 3)):
        room.spawner(*pos)
    # Two broken walls make a nave with a spawner in it and an aisle on either side.
    for x, heights in ((5, {5: 4, 6: 3, 7: 1, 10: 2, 11: 4}), (11, {5: 4, 6: 2, 9: 1, 10: 3, 11: 4})):
        for z, height in heights.items():
            room.box((x, 1, z), (x, height, z), L)
        for z in (5, 11):
            room.set(x, 2, z, C)
            room.set(x, 5, z, L)
            room.set(x, 6, z, C)
        for z in (6, 10):
            room.set(x, 1, z, C)
    room.set(8, 1, 6, HULL)
    room.set(8, 1, 10, RUST)
    room.column(3, 3, post(2), quarters=[0, 2])
    room.column(1, 5, [L, C, L])
    wreck(room, 1, 1, 0, 2)
    wreck(room, 1, 1, 2, 2)
    room.column(1, 1, [L, C, G(13)], quarters=[1, 3])
    return room


def glyph():
    # No loose glyph stones and no floor runes here: the only glyphs in the room are the answer.
    room = Room("sealed_site_glyph")
    shell(room, lambda dx, dz: RL if max(dx, dz) in (2, 5) else RH if max(dx, dz) == 0 else None, (RH, RL), 0,
          runes=False)
    ribs(room)
    room.set(8, 1, 8, L)
    room.set(8, 2, 8, fixture("glyph_lock", facing="south"))
    room.set(8, 3, 8, C)
    # The answer runs over the north door, read from the lock. Left to right facing north is low x to high x.
    room.box((5, 5, 1), (11, 5, 1), L)
    room.box((5, 6, 1), (11, 6, 1), L)
    for index, x in enumerate((6, 7, 9, 10)):
        room.set(x, 5, 1, fixture("glyph_clue", index=index, glyph=0))
    room.set(8, 5, 1, C)
    # Rows of archive shelves with crystals between them.
    room.column(6, 6, [C, L])
    for z in (4, 5, 11, 12):
        for x in (4, 12):
            room.box((x, 1, z), (x, 4, z), L)
            room.set(x, 1 if z in (5, 11) else 3, z, C)
    for z in (2, 14):
        for x in (2, 14):
            room.box((x, 1, z), (x, 6, z), L)
            room.set(x, 2, z, C)
    room.column(5, 2, [L, C, L])
    room.column(11, 2, [L, C, L])
    return room


def conduit():
    room = Room("sealed_site_conduit")
    shell(room, lambda dx, dz: RH if max(dx, dz) == 4 else RL if max(dx, dz) < 4 else None, (RH, RH, RL), 2)
    # Every piece lies within three blocks of the middle: a turned piece looks eight blocks around it, so this keeps
    # the room's source in reach of all of them and another conduit room next door out of reach.
    def piece(x, z, facing, corner=False):
        room.set(x, 1, z, fixture("conduit", facing=facing, corner=corner, powered=False))

    room.set(5, 1, 5, fixture("conduit_source", facing="east"))
    for x in (6, 7, 8, 9):
        piece(x, 5, "east")
    piece(10, 5, "south", True)
    for z in (6, 7, 8, 9):
        piece(10, z, "north")
    piece(10, 10, "west", True)
    piece(9, 10, "east")
    piece(8, 10, "north", True)
    piece(8, 9, "north")
    room.set(8, 1, 8, fixture("conduit_lock", powered=False))
    for x, z, facing, corner in ((6, 7, "north", True), (6, 8, "east", False), (9, 8, "south", True),
                                 (6, 10, "east", True), (8, 6, "north", False)):
        piece(x, z, facing, corner)
    room.set(8, 7, 8, HULL)
    room.set(8, 6, 8, C)
    # Dead generators in the corners, with one crystal cell still running in each.
    for quarter in range(4):
        wreck(room, 1, 1, quarter, 2)
        room.column(3, 1, [C, RUST], quarters=[quarter])
        room.column(1, 5, [HULL, C, HULL, HULL, HULL, HULL], quarters=[quarter])
        room.column(5, 1, [HULL, C, HULL, HULL, HULL, HULL], quarters=[quarter])
    room.column(4, 4, [C, HULL], quarters=[0, 1, 2, 3])
    room.column(3, 3, [HULL, RUST, G(3), C, HULL, HULL, HULL])
    return room


def resonance():
    room = Room("sealed_site_resonance")
    shell(room, lambda dx, dz: RL if dx * dx + dz * dz in range(20, 34) else RH if dx + dz == 2 else None,
          (RL, RF), 7)
    ribs(room)
    # PuzzleUnlock opens doors within eight blocks of the pylon tuned last, which must therefore be on the room's
    # axis whichever pylon that is: three of them stand in one column. (A pylon counts others two blocks up or down,
    # so a fourth one would be missed.) A tuning crystal lies on either side of each, readable from both faces.
    for index in range(3):
        room.set(8, 1 + index, 8, fixture("resonance_pylon", index=index, pitch=0, target=0))
        for x in (7, 9):
            room.set(x, 1 + index, 8, fixture("resonance_clue", index=index, tone=0))
    room.box((7, 4, 8), (9, 4, 8), L)
    room.set(8, 5, 8, C)
    room.box((8, 6, 8), (8, 7, 8), L)
    # Organ pipes climbing toward the corners.
    for x, z, height in ((4, 5, 2), (5, 4, 2), (3, 4, 4), (4, 3, 4), (3, 3, 7), (2, 4, 5), (4, 2, 5)):
        room.column(x, z, [L] * (height - 1) + [C])
    room.column(3, 3, [C, G(8)], y=2)
    room.column(4, 5, [C])
    room.column(1, 5, [L, C, L])
    return room


def ballast():
    room = Room("sealed_site_ballast")
    shell(room, lambda dx, dz: RH if max(dx, dz) in (1, 5) else None, (RL, RH, RL, RL), 11)
    ribs(room)
    # Plates stay within three blocks of the middle, so a sealed vault next door never counts them as its own.
    plates = ((8, 5), (5, 10), (11, 10))
    for x, z in plates:
        room.set(x, 0, z, RL)
        room.set(x, 1, z, fixture("ballast_plate", target=1))
    # The scale: a column with three arms, each hanging over its plate.
    room.box((8, 1, 8), (8, 6, 8), L)
    room.set(8, 1, 8, C)
    room.set(8, 3, 8, G(10))
    room.set(8, 4, 8, C)
    room.box((8, 6, 5), (8, 6, 7), L)
    room.box((5, 6, 9), (11, 6, 9), L)
    for x, z in plates:
        room.set(x, 6, z, L)
        room.set(x, 5, z, C)
    room.around(6, 0, 4, rune(2, 3))
    room.around(10, 0, 4, rune(3, 6))
    # A bin of weights, in case nobody carries anything they can spare.
    room.chest((3, 1, 3), "sealed_site_ballast")
    room.column(2, 3, [HULL, C], quarters=[0])
    room.column(3, 2, [HULL, C], quarters=[0])
    room.set(2, 1, 2, HULL)
    for quarter in (1, 2, 3):
        room.column(3, 3, post(14), quarters=[quarter])
        room.column(2, 3, [L, L], quarters=[quarter])
        room.column(3, 2, [L], quarters=[quarter])
    room.column(1, 5, [L, C, L])
    room.column(1, 1, [L] * 7)
    return room


def keycard():
    room = Room("sealed_site_keycard")
    shell(room, lambda dx, dz: RH if dx < 2 or dz < 2 else None, (RH, RH, RL), 1)
    ribs(room)
    # A survey checkpoint the Lattice has grown back over.
    room.set(8, 1, 8, HULL)
    room.set(8, 2, 8, fixture("card_reader", facing="south", tier=1, accepted=False))
    room.set(8, 3, 8, C)
    for x in (6, 10):
        room.box((x, 1, 8), (x, 2, 8), HULL)
        room.set(x, 2, 8, C)
    # The strongroom: two walls, one way in, and a spawner standing in it.
    room.box((1, 1, 5), (3, 4, 5), HULL)
    room.box((5, 1, 1), (5, 4, 3), HULL)
    room.set(2, 3, 5, RUST)
    room.set(5, 1, 2, RUST)
    room.set(3, 2, 5, C)
    room.set(5, 2, 3, C)
    room.box((1, 5, 1), (5, 5, 5), RUST)
    room.box((2, 5, 2), (4, 5, 4), HULL)
    room.set(1, 1, 1, HULL)
    room.set(1, 2, 1, C)
    room.vault((2, 1, 2), "sealed_site_keycard", False)
    room.spawner(3, 1, 4)
    wreck(room, 1, 3, 1, 2)
    room.column(3, 3, post(7), quarters=[2])
    room.column(1, 1, [L, C, L, L], quarters=[1, 2, 3])
    room.column(5, 3, [HULL, C, RUST], quarters=[1, 2])
    room.column(4, 4, [C, L, L], quarters=[1, 2, 3])
    room.column(1, 5, [L, C, L], quarters=[1, 2, 3])
    return room


def relic():
    room = Room("sealed_site_relic")
    shell(room, lambda dx, dz: RL if dx + dz in (4, 8) else RH if max(dx, dz) == 1 else None, (RF, RL, RL), 5)
    ribs(room)
    room.box((7, 1, 8), (9, 1, 8), L)
    room.set(8, 2, 8, fixture("relic_socket", facing="south", chapter=1, lit=False))
    room.set(8, 3, 8, C)
    room.set(7, 2, 8, G(0))
    room.set(9, 2, 8, G(0))
    # The shrine: a sealed vault on a dais under a canopy, in plain sight of the socket.
    room.box((12, 1, 2), (14, 1, 4), F)
    for x, z in ((14, 2), (14, 4), (12, 2)):
        room.box((x, 2, z), (x, 5, z), L)
        room.set(x, 3, z, C)
    room.box((12, 6, 2), (14, 6, 4), L)
    room.set(13, 6, 3, C)
    room.vault((13, 2, 3), "sealed_site_side", True)
    for quarter in (0, 2, 3):
        room.column(3, 3, post(0), quarters=[quarter])
        room.column(5, 3, [L, C, L], quarters=[quarter])
        room.column(3, 5, [G(0), L], quarters=[quarter])
        room.column(1, 1, [L, C, L], quarters=[quarter])
    room.column(5, 5, [C], y=1)
    room.set(11, 1, 5, C)
    return room


def treasure():
    room = Room("sealed_site_treasure")
    shell(room, lambda dx, dz: RH if max(dx, dz) in (3, 6) else RL if max(dx, dz) < 3 else None, (RL, RL, RL, RF), 8)
    ribs(room, crystals=False)
    # The vault stands under a canopy of four pillars in the middle, with one watchman.
    room.box((7, 1, 7), (9, 1, 9), F)
    room.vault((8, 2, 8), "sealed_site_side", False)
    room.column(6, 6, [L, C, G(15), L, L])
    room.box((6, 6, 6), (10, 6, 10), L)
    room.box((7, 6, 7), (9, 6, 9), A)
    room.set(8, 7, 8, L)
    room.set(8, 6, 8, C)
    room.spawner(4, 1, 12)
    room.column(3, 3, [L, C, L, L, L, C, L], quarters=[0, 1, 2])
    for quarter in range(4):
        room.column(1, 1, [C, C, L], quarters=[quarter])
        room.column(2, 1, [C, L], quarters=[quarter])
        room.column(1, 2, [L], quarters=[quarter])
        room.column(1, 5, [L, C, L], quarters=[quarter])
        room.column(5, 1, [L, G(quarter * 3), L], quarters=[quarter])
    return room


def timed():
    room = Room("sealed_site_timed")
    shell(room, lambda dx, dz: RR if max(dx, dz) == 5 else RH if max(dx, dz) == 7 and (dx + dz) % 2 else None,
          (RR, RH), 13)
    ribs(room, crystals=False)
    # A stepped deck. The outer and inner rings are live; the ring between them is dead, but walls stand on it
    # straight across from each door, so the direct line is never the way in.
    for x in range(4, 13):
        for z in range(4, 13):
            ring = max(abs(x - 8), abs(z - 8))
            room.set(x, 1, z, GRATE if ring in (2, 4) else F)
    for offset, blocks in ((-1, [L, L, L]), (0, [L, C, L]), (1, [L, L])):
        room.column(8 + offset, 5, blocks, y=2)
    room.column(4, 4, [L, C, L, L, L, C], y=2)
    room.column(4, 4, [L])
    room.set(8, 1, 8, L)
    room.vault((8, 2, 8), "sealed_site_side", False)
    room.column(7, 7, [C], y=1)
    for x, z in ((8, 7), (8, 9), (7, 8), (9, 8)):
        room.set(x, 1, z, L)
    room.set(8, 7, 8, L)
    room.set(8, 6, 8, C)
    room.column(2, 2, [L, C, HULL, G(5), HULL, HULL, HULL])
    room.column(5, 1, [HULL, C, RUST])
    room.column(1, 5, [RUST, C, HULL])
    return room


def boss():
    room = Room("sealed_site_boss", (33, 12, 33))
    middle = 16
    for x in range(1, 32):
        for z in range(1, 32):
            dx, dz = x - middle, z - middle
            distance = dx * dx + dz * dz
            if 132 <= distance <= 156 or 25 <= distance <= 34:
                room.set(x, 0, z, RH)
            elif distance < 132 and (dx == 0 or dz == 0 or abs(dx) == abs(dz)):
                room.set(x, 0, z, RL)
            if x % 8 == 0 or z % 8 == 0:
                room.set(x, 11, z, RH if x % 8 == 0 and z % 8 == 0 else RF)
    for i in range(1, 32):
        room.around(i, 5, 0, RH if i % 4 == 0 else RL)
        room.around(i, 6, 0, RF)
        room.around(i, 9, 0, RH if i % 8 in (3, 4, 5) else RF)
    for x in (0, 16, 32):
        for z in (0, 16, 32):
            if (x, z) != (16, 16):
                room.box((x, 1, z), (x, 10, z), RH)
    # Rings of glowing runes light the floor the fight happens on.
    count = 0
    for x in range(1, 32):
        for z in range(1, 32):
            dx, dz = x - middle, z - middle
            if dx % 4 == dz % 4 and dx % 2 == 0:
                room.set(x, 0, z, rune(count, count * 5))
                count += 1
    # Four broad pillars for cover, nine blocks out, tied to the roof.
    for x in (9, 10):
        for z in (9, 10):
            room.column(x, z, [L, C if x == z else G(x + z), L, L, G(x * z), L, L, C, L, L])
    for x, z in ((8, 9), (9, 8), (11, 10), (10, 11)):
        room.column(x, z, [L, L], y=9)
    # Corner towers and wall buttresses, clear of every doorway.
    for x in range(1, 5):
        for z in range(1, 5):
            height = 10 if x + z <= 4 else 6 if x + z <= 5 else 0
            for y in range(1, height + 1):
                room.around(x, y, z, L)
    for x, z in ((1, 4), (4, 1), (2, 3), (3, 2)):
        room.around(x, 2, z, C)
        room.around(x, 5, z, G(x * 4 + z))
    room.column(5, 5, [L, C])
    for z in (12, 20):
        for quarter in (1, 3):
            tx, tz = room.turned(z, 1, quarter)
            room.box((tx, 1, tz), (tx, 10, tz), L)
            for y, block in ((2, C), (4, G(z)), (7, C)):
                room.set(tx, y, tz, block)
    for x in (12, 20):
        for z in (1, 31):
            room.box((x, 1, z), (x, 10, z), L)
            for y, block in ((2, C), (4, G(x)), (7, C)):
                room.set(x, y, z, block)
    # A great lamp over the middle, far above the Warden's reach.
    room.box((14, 10, 14), (18, 10, 18), L)
    room.box((15, 9, 15), (17, 9, 17), C)
    room.set(16, 8, 16, C)
    for offset in (-5, 5):
        room.set(16 + offset, 10, 16, C)
        room.set(16, 10, 16 + offset, C)
    # The reward, on a dais against the north wall.
    room.box((13, 1, 1), (19, 1, 5), L)
    room.box((14, 1, 2), (18, 1, 4), F)
    for x in (13, 19):
        room.box((x, 2, 1), (x, 6, 1), L)
        room.set(x, 3, 1, C)
        room.set(x, 2, 5, C)
    room.box((14, 6, 1), (18, 6, 1), L)
    for i, x in enumerate((14, 15, 16, 17, 18)):
        room.set(x, 5, 1, G(i * 3 + 1))
    room.vault((16, 2, 3), "sealed_site_boss", True)
    # The way home, shut until the Warden falls.
    room.gate(16, 29, False)
    for x in (13, 19):
        room.box((x, 1, 29), (x, 3, 29), L)
        room.set(x, 2, 29, C)
    room.box((15, 5, 29), (17, 5, 29), L)
    room.set(16, 5, 29, C)
    return room


ROOMS = (entry, guard_a, guard_b, guard_c, glyph, conduit, resonance, ballast, keycard, relic, treasure, timed, boss)


def templates():
    return {"templates": [make().spec() for make in ROOMS]}


# ---------------------------------------------------------------- loot

def between(low, high):
    return low if low == high else {"type": "minecraft:uniform", "min": low, "max": high}


def item(name, low=1, high=1, weight=None):
    entry = {"type": "minecraft:item", "name": name}
    if weight:
        entry["weight"] = weight
    if high > 1:
        entry["functions"] = [{"function": "minecraft:set_count", "count": between(low, high)}]
    return entry


def table_entry(name):
    return {"type": "minecraft:loot_table", "value": NS + name}


def tag(name, weight):
    return {"type": "minecraft:tag", "name": NS + "loot/" + name, "expand": True, "weight": weight}


def pool(rolls, *entries, chance=None):
    out = {"rolls": rolls, "entries": list(entries)}
    if chance is not None:
        out["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return out


def chest(*pools):
    return {"type": "minecraft:chest", "pools": list(pools)}


ALLOY = "nerolandcore:nero_alloy_plate"
CRYSTAL_SHARD = "nerolandcore:void_crystal_shard"
STARSTEEL = "nerolandcore:starsteel_ingot"

# Rolls of the shared tier tables 1 to 4 in a site of each tier.
SIDE_ROLLS = {1: (1, 1, 0, 0), 2: (1, 2, 0, 0), 3: (0, 2, 1, 0), 4: (0, 2, 2, 0), 5: (0, 2, 3, 0)}
BOSS_ROLLS = {1: (0, 2, 1, 0), 2: (0, 2, 2, 0), 3: (0, 2, 2, 1), 4: (0, 2, 3, 1), 5: (0, 2, 3, 2)}


def tier_pools(rolls):
    return [pool(count, table_entry(f"tier/{tier}")) for tier, count in enumerate(rolls, 1) if count]


def shards(low, high):
    return pool(between(low, high), table_entry("chests/sealed_site_shard"))


def side_table(tier):
    return chest(shards(1, 1 + tier // 2), pool(1, item(ALLOY, tier, tier + 1)), *tier_pools(SIDE_ROLLS[tier]))


def boss_table(tier):
    materials = [pool(1, item(ALLOY, tier + 1, tier + 3)), pool(1, item(CRYSTAL_SHARD, tier, tier + 1))]
    if tier >= 2:
        materials.append(pool(1, item(STARSTEEL, tier // 2, tier - 1)))
    return chest(shards(1, tier + 1), *materials, *tier_pools(BOSS_ROLLS[tier]))


def warden_table():
    return {"type": "minecraft:entity", "pools": [
        pool(between(2, 4), tag("salvage_metal", 3), tag("salvage_circuitry", 2),
             item("minecraft:iron_nugget", 2, 6, weight=3)),
        pool(1, item(ALLOY, 1, 2)),
        pool(1, tag("components_machine", 2), tag("components_power", 1), item("minecraft:copper_ingot", weight=1),
             chance=0.5)]}


def loot_tables():
    out = {
        "chests/sealed_site_keycard": chest(pool(1, item(NS + "survey_keycard"))),
        # Three plates take at most 24 items; this leaves plenty for a dropped or despawned stack.
        "chests/sealed_site_ballast": chest(pool(2, item(NS + "latticework", 32, 32))),
        "chests/sealed_site_shard": chest(pool(1, *[
            {"type": "minecraft:item", "name": NS + "data_shard", "functions": [
                {"function": "minecraft:set_components", "components": {NS + "log_id": f"{NS}lattice.{n}"}}]}
            for n in range(1, 7)])),
        "entities/warden_sentinel": warden_table()}
    for tier in TIERS:
        out[f"chests/sealed_site_side_t{tier}"] = side_table(tier)
        out[f"chests/sealed_site_boss_t{tier}"] = boss_table(tier)
    return out


def to_263(value):
    """The 26.3 loot syntax; mirrors LootDataTest.to263, which compares the two resource sets."""
    if isinstance(value, list):
        return [to_263(child) for child in value]
    if not isinstance(value, dict):
        return value

    def typed(child, key):
        return {"type" if name == key else name: to_263(inner) for name, inner in child.items()}

    out = {}
    for name, child in value.items():
        if name in ("functions", "conditions"):
            renamed = [typed(entry, name[:-1]) for entry in child]
            out["modifier" if name == "functions" else "condition"] = renamed[0] if len(renamed) == 1 else renamed
        else:
            out[name] = to_263(child)
    if out.get("type") == "minecraft:tag" and "name" in out:
        out["items"] = "#" + out.pop("name")
    return out


# ---------------------------------------------------------------- output

def files():
    out = {SPEC: templates()}
    for name, table in loot_tables().items():
        out[DATA / "loot_table" / (name + ".json")] = table
        modern = to_263(table)
        if modern != table:
            out[DATA_263 / "loot_table" / (name + ".json")] = modern
    return out


def render(data):
    if "templates" not in data:
        return json.dumps(data, indent=2) + "\n"
    # One entry a line: the spec is long, and a changed fill should read as one changed line.
    lines = ["{", ' "templates": [']
    for index, spec in enumerate(data["templates"]):
        lists = [key for key, value in spec.items() if isinstance(value, list) and key != "size"]
        lines.append(f'  {{"name": {json.dumps(spec["name"])}, "size": {json.dumps(spec["size"])},')
        for key in lists:
            lines.append(f'   "{key}": [')
            lines += ["    " + json.dumps(entry) + ("," if n < len(spec[key]) - 1 else "")
                      for n, entry in enumerate(spec[key])]
            lines.append("   ]" + ("," if key != lists[-1] else ""))
        lines.append("  }" + ("," if index < len(data["templates"]) - 1 else ""))
    return "\n".join([*lines, " ]", "}"]) + "\n"


def main(argv):
    drift = []
    for path, data in files().items():
        text = render(data)
        if "--check" in argv:
            if not path.exists() or path.read_text(encoding="utf-8") != text:
                drift.append(str(path.relative_to(ROOT)))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text, encoding="utf-8")
    if drift:
        print("Out of date (run python3 tools/sealed_site_layout.py):\n  " + "\n  ".join(drift))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
