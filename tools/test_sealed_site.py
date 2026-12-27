"""Shell, walkability, puzzle and loot tests for the sealed site's rooms and tables."""
import copy
import itertools
import json
import re
import unittest
from collections import deque

import sealed_site_layout as layout
from build_templates import ROOT, SPEC_DIRECTORY, build_template
from test_build_templates import conduit_reaches_lock
from test_lattice_temple import cells as block_ids

AIR = "minecraft:air"
SMALL, BOSS = [17, 9, 17], [33, 12, 33]
DOORS = {17: (8,), 33: (8, 24)}
UNLOCK_H, UNLOCK_V = 8, 4   # PuzzleUnlock reach
PLATE_H, PLATE_V = 6, 3     # VaultRewardService.PUZZLE_RADIUS, and the engine's reach from (8, 1, 8)
CONDUIT_REACH = 8           # ConduitBlock.ROOM_REACH
PYLON_H, PYLON_V = 6, 2     # ResonancePylonBlock.room
SPAWN_SPREAD = 3            # RuinSpawnerBlockEntity.findSpot
MAX_STACKS = 64             # ClaimLedger.MAX_RESERVED_STACKS
WALL_FIXTURES = {"neroruins:reinforced_latticework", "neroruins:reinforced_lattice_floor",
                 "neroruins:reinforced_survey_hull", "neroruins:reinforced_rusted_survey_hull"}
UNBREAKABLE = WALL_FIXTURES | {"neroruins:glyph_clue", "neroruins:precursor_gate_frame",
                               "neroruins:precursor_gate_core"}
FLAT = {AIR, "neroruins:conduit", "neroruins:ballast_plate"}
LIGHT = {"resonance_crystal_block": 7, "glyph_stone": 5, "glyph_clue": 5, "resonance_clue": 9, "resonance_pylon": 6,
         "conduit_source": 8, "ruin_spawner": 6, "arc_grate": 4, "glyph_lock": 4, "conduit_lock": 2, "card_reader": 3,
         "relic_socket": 3}
CENTRE_LOCK = {"glyph": "glyph_lock", "conduit": "conduit_lock", "keycard": "card_reader", "relic": "relic_socket"}
CONTENTS = {  # room: (vaults as (puzzle, table), spawners)
    "entry": ([], 0), "guard_a": ([], 2), "guard_b": ([], 3), "guard_c": ([], 3), "glyph": ([], 0), "conduit": ([], 0),
    "resonance": ([], 0), "ballast": ([], 0), "keycard": ([(False, "keycard")], 1), "relic": ([(True, "side")], 0),
    "treasure": ([(False, "side")], 1), "timed": ([(False, "side")], 0), "boss": ([(True, "boss")], 0)}


def load():
    return {t["name"].removeprefix("sealed_site_"): t
            for t in json.loads((SPEC_DIRECTORY / "sealed_site.json").read_text("utf-8"))["templates"]}


def full_blocks(spec):
    out = {}
    for fill in spec["fills"]:
        ranges = [range(a, b + 1) for a, b in zip(fill["from"], fill["to"])]
        for pos in itertools.product(*ranges):
            out[pos] = fill["block"]
    return out


def find(grid, name):
    return sorted(pos for pos, block in grid.items() if block == "neroruins:" + name)


def shell_problems(size, grid):
    return [pos for pos in itertools.product(*map(range, size))
            if any(n in (0, limit - 1) for n, limit in zip(pos, size)) and grid.get(pos) not in UNBREAKABLE]


def doorways(size):
    """Every place a doorway can be carved: wall cells with the plain shell around it, and the floor before it."""
    last = size[0] - 1
    for middle in DOORS[size[0]]:
        for side in range(4):
            def at(along, deep):
                return [(along, deep), (last - deep, along), (along, last - deep), (deep, along)][side]
            wall = [at(middle + a, 0) for a in range(-2, 3)]
            lane = [at(middle + a, deep) for a in range(-2, 3) for deep in (1, 2, 3)]
            yield wall, lane


def doorway_problems(size, grid):
    found = []
    for wall, lane in doorways(size):
        found += [(x, y, z) for x, z in wall for y in range(5) if grid[(x, y, z)] not in WALL_FIXTURES]
        found += [(x, y, z) for x, z in lane for y in (1, 2, 3) if grid[(x, y, z)] != AIR]
        found += [(x, 0, z) for x, z in lane if grid[(x, 0, z)] in FLAT]
    return found


def gate_opening(grid):
    return {(x + dx, y, z) for x, _, z in find(grid, "precursor_gate_core") for dx in (-1, 0, 1) for y in (1, 2, 3)}


def walk(grid, start, climb=False):
    """Cells a player reaches on foot. Without climb it stays on bare floor: no steps, traps, fixtures or gate."""
    opening = gate_opening(grid)
    passable = FLAT if climb else {AIR}

    def stands(pos):
        x, y, z = pos
        below = grid.get((x, y - 1, z))
        return (pos not in opening and grid.get(pos) in passable and grid.get((x, y + 1, z)) in passable
                and below is not None and below not in FLAT and (climb or below != "neroruins:arc_grate"))

    seen = {start} if stands(start) else set()
    queue = deque(seen)
    while queue:
        x, y, z = queue.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in ((0, 1, -1) if climb else (0,)):
                nxt = (x + dx, y + dy, z + dz)
                if nxt not in seen and stands(nxt) and (dy != 1 or grid.get((x, y + 2, z)) == AIR):
                    seen.add(nxt)
                    queue.append(nxt)
    return seen


def joined_problems(size, grid):
    lanes = [(x, 1, z) for _, lane in doorways(size) for x, z in lane]
    seen = walk(grid, lanes[0])
    return [pos for pos in lanes if pos not in seen]


def reaches(seen, pos):
    """Something stands beside pos, with its feet level with it or up to two blocks below."""
    x, y, z = pos
    return any((x + dx, y - dy, z + dz) in seen for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in range(3))


def light(grid):
    see_through = FLAT | {"minecraft:chest"} | {"neroruins:" + n for n in (
        "conduit_source", "conduit_lock", "resonance_pylon", "ruin_spawner")}
    levels = {}
    waiting = {level: [] for level in range(16)}
    for pos, block in grid.items():
        waiting[LIGHT.get(block.split(":")[1], 0)].append(pos)
    for level in range(15, 0, -1):
        for pos in waiting[level]:
            if levels.get(pos, 0) >= level:
                continue
            levels[pos] = level
            for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                nxt = (pos[0] + dx, pos[1] + dy, pos[2] + dz)
                if grid.get(nxt) in see_through:
                    waiting[level - 1].append(nxt)
    return levels


class SealedSiteTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.specs = load()
        cls.grids = {name: block_ids(spec) for name, spec in cls.specs.items()}

    def rooms(self):
        return [(name, spec["size"], self.grids[name]) for name, spec in self.specs.items()]

    # -- files

    def test_checked_in_files_match_the_authoring_script(self):
        for path, data in layout.files().items():
            with self.subTest(file=path.name):
                text = path.read_text("utf-8")
                self.assertEqual(layout.render(data), text)
                self.assertEqual(data, json.loads(text))

    def test_rooms_have_the_agreed_names_sizes_and_no_connectors(self):
        self.assertEqual(set(CONTENTS), set(self.specs))
        for name, spec in self.specs.items():
            self.assertEqual(BOSS if name == "boss" else SMALL, spec["size"])
            self.assertNotIn("connectors", spec)
            self.assertEqual(spec["size"][0] * spec["size"][1] * spec["size"][2], len(self.grids[name]))
            build_template(spec)

    def test_vault_and_spawner_counts_and_tables(self):
        for name, spec in self.specs.items():
            with self.subTest(room=name):
                vaults, spawners = CONTENTS[name]
                self.assertEqual([(p, "neroruins:chests/sealed_site_" + t) for p, t in vaults],
                                 [(v["puzzle"], v["loot_table"]) for v in spec.get("vaults", [])])
                self.assertEqual({"neroruins:sealed_site"} if vaults else set(),
                                 {v["structure"] for v in spec.get("vaults", [])})
                self.assertEqual(spawners, len(spec.get("spawners", [])))
                for spawner in spec.get("spawners", []):
                    self.assertEqual(("neroruins:lattice_temple", 1), (spawner["table"], spawner["tier"]))
                    for axis in (0, 2):  # A guardian never appears through the wall in the next room.
                        self.assertTrue(SPAWN_SPREAD <= spawner["pos"][axis] <= 16 - SPAWN_SPREAD)

    # -- shell and floor

    def test_the_whole_shell_is_unbreakable(self):
        for name, size, grid in self.rooms():
            self.assertEqual([], shell_problems(size, grid), name)
        broken = dict(self.grids["glyph"])
        broken[(3, 0, 3)] = "neroruins:lattice_floor"
        self.assertEqual([(3, 0, 3)], shell_problems(SMALL, broken))

    def test_doorways_can_be_carved_in_any_wall_onto_clear_floor(self):
        for name, size, grid in self.rooms():
            self.assertEqual([], doorway_problems(size, grid), name)
        broken = dict(self.grids["glyph"])
        broken[(8, 1, 14)] = "neroruins:latticework"
        broken[(6, 4, 0)] = "neroruins:glyph_clue"
        self.assertEqual({(8, 1, 14), (6, 4, 0)}, set(doorway_problems(SMALL, broken)))

    def test_every_doorway_is_joined_by_plain_floor(self):
        for name, size, grid in self.rooms():
            self.assertEqual([], joined_problems(size, grid), name)
        broken = dict(self.grids["treasure"])
        for i in range(1, 16):
            broken[(i, 1, 4)] = "neroruins:latticework"
        self.assertTrue(joined_problems(SMALL, broken))

    def test_fixtures_can_be_reached_on_foot(self):
        kinds = ("glyph_lock", "conduit_lock", "card_reader", "relic_socket", "resonance_pylon", "vault_cache",
                 "conduit", "conduit_source")
        for name, _, grid in self.rooms():
            seen = walk(grid, (8, 1, 2), climb=True)
            for kind in kinds:
                for pos in find(grid, kind):
                    if kind != "conduit":
                        self.assertTrue(reaches(seen, pos), (name, kind, pos))
                    else:
                        self.assertTrue(pos in seen or reaches(seen, pos), (name, kind, pos))
            for x, y, z in [p for p, block in grid.items() if block == "minecraft:chest"]:
                self.assertTrue(reaches(seen, (x, y, z)))
                self.assertEqual(AIR, grid[(x, y + 1, z)])

    def test_floors_are_lit(self):
        for name, _, grid in self.rooms():
            levels = light(grid)
            for pos in walk(grid, (8, 1, 2)):
                self.assertGreaterEqual(levels.get(pos, 0), 2, (name, pos))

    # -- puzzles

    def test_locks_stand_in_the_middle_and_reach_every_doorway(self):
        locks = set(CENTRE_LOCK.values()) | {"resonance_pylon"}
        for name, size, grid in self.rooms():
            found = [(kind, pos) for kind in sorted(locks) for pos in find(grid, kind)]
            if name in CENTRE_LOCK:
                self.assertEqual([CENTRE_LOCK[name]], [kind for kind, _ in found])
            elif name != "resonance":
                self.assertEqual([], found)
            for _, (x, y, z) in found:
                self.assertEqual((8, 8), (x, z))
                self.assertIn(y, range(1, 5))
                for wall, _ in doorways(size):
                    for wx, wz in wall:
                        self.assertLessEqual(max(abs(wx - x), abs(wz - z)), UNLOCK_H)
                self.assertTrue(y - UNLOCK_V <= 1 and 2 <= y + UNLOCK_V)

    def test_a_sealed_vault_in_a_lock_room_is_in_its_locks_reach(self):
        lock, vault = find(self.grids["relic"], "relic_socket")[0], self.specs["relic"]["vaults"][0]["pos"]
        self.assertTrue(abs(vault[0] - lock[0]) <= UNLOCK_H and abs(vault[2] - lock[2]) <= UNLOCK_H
                        and abs(vault[1] - lock[1]) <= UNLOCK_V)

    def test_glyph_answer_is_one_row_read_left_to_right_from_the_lock(self):
        blocks = full_blocks(self.specs["glyph"])
        clues = {pos: block["properties"]["index"] for pos, block in blocks.items()
                 if isinstance(block, dict) and block["id"] == "neroruins:glyph_clue"}
        self.assertEqual(["0", "1", "2", "3"], [clues[pos] for pos in sorted(clues)])  # facing north, left is low x
        self.assertEqual(1, len({(y, z) for _, y, z in clues}))
        self.assertEqual([], find(self.grids["glyph"], "glyph_stone"))
        lock = blocks[(8, 2, 8)]
        self.assertEqual("south", lock["properties"]["facing"])
        for x, y, z in clues:  # A clear line to each stone from the eyes of a player beside the lock.
            ex, ey, ez = 7.5, 2.62, 8.5
            for step in range(100):
                t = step / 100
                at = tuple(int(e + (target - e) * t) for e, target in zip((ex, ey, ez), (x + .5, y + .5, z + 1.01)))
                self.assertEqual(AIR, self.grids["glyph"][at], (x, y, z))

    def test_conduits_are_solvable_and_out_of_reach_of_the_next_room(self):
        blocks = full_blocks(self.specs["conduit"])
        self.assertTrue(conduit_reaches_lock(blocks))
        turned = copy.deepcopy(blocks)
        turned[(8, 1, 9)]["properties"]["facing"] = "east"
        self.assertFalse(conduit_reaches_lock(turned))
        parts = [p for kind in ("conduit", "conduit_source", "conduit_lock") for p in find(self.grids["conduit"], kind)]
        self.assertEqual({1}, {y for _, y, _ in parts})
        offset = max(max(abs(x - 8), abs(z - 8)) for x, _, z in parts)
        self.assertLessEqual(2 * offset, CONDUIT_REACH)
        self.assertGreater(16 - 2 * offset, CONDUIT_REACH)

    def test_resonance_pylons_all_hear_each_other_and_have_their_crystals(self):
        blocks = full_blocks(self.specs["resonance"])
        pylons = find(self.grids["resonance"], "resonance_pylon")
        self.assertGreaterEqual(len(pylons), 3)
        for a, b in itertools.combinations(pylons, 2):
            self.assertTrue(abs(a[1] - b[1]) <= PYLON_V and max(abs(a[0] - b[0]), abs(a[2] - b[2])) <= PYLON_H)
        for x, y, z in pylons:
            index = blocks[(x, y, z)]["properties"]["index"]
            for side in (x - 1, x + 1):
                clue = blocks[(side, y, z)]
                self.assertEqual(("neroruins:resonance_clue", index), (clue["id"], clue["properties"]["index"]))
            self.assertEqual(AIR, self.grids["resonance"][(x, y, z - 1)])
            self.assertEqual(AIR, self.grids["resonance"][(x, y, z + 1)])

    def test_ballast_plates_are_in_reach_have_weights_and_cannot_open_a_neighbour(self):
        plates = find(self.grids["ballast"], "ballast_plate")
        self.assertIn(len(plates), (3, 4))
        for x, y, z in plates:
            self.assertLessEqual(max(abs(x - 8), abs(z - 8)), PLATE_H)
            self.assertLessEqual(abs(y - 1), PLATE_V)
            self.assertEqual(AIR, self.grids["ballast"][(x, y + 1, z)])
        table = layout.loot_tables()[self.specs["ballast"]["containers"][0]["loot_table"].split(":")[1]]
        weights = sum(p["rolls"] * e["functions"][0]["count"] for p in table["pools"] for e in p["entries"])
        self.assertGreaterEqual(weights, 2 * 8 * len(plates), "twice the most the plates can ask for")
        # Trying a sealed vault counts every plate within six blocks, so a solved ballast room beside a relic room
        # must stay further away than that however the two are turned.
        plate_offset = max(max(abs(x - 8), abs(z - 8)) for x, _, z in plates)
        x, _, z = self.specs["relic"]["vaults"][0]["pos"]
        self.assertGreater(16 - plate_offset - max(abs(x - 8), abs(z - 8)), PLATE_H)
        self.assertGreater(self.specs["boss"]["vaults"][0]["pos"][2] + 8 - plate_offset, PLATE_H)

    def test_keycard_and_relic_rooms_ask_for_the_right_thing(self):
        reader = full_blocks(self.specs["keycard"])[(8, 2, 8)]
        self.assertEqual(("1", "false"), (reader["properties"]["tier"], reader["properties"]["accepted"]))
        self.assertEqual("1", full_blocks(self.specs["relic"])[(8, 2, 8)]["properties"]["chapter"])
        card = layout.loot_tables()["chests/sealed_site_keycard"]["pools"]
        entry = {"type": "minecraft:item", "name": "neroruins:survey_keycard"}
        self.assertEqual([{"rolls": 1, "entries": [entry]}], card)

    def test_the_timed_vault_lies_behind_live_grates(self):
        grid = self.grids["timed"]
        vault = tuple(self.specs["timed"]["vaults"][0]["pos"])
        self.assertTrue(reaches(walk(grid, (8, 1, 2), climb=True), vault))
        ring = [(x, z) for x in range(4, 13) for z in range(4, 13) if max(abs(x - 8), abs(z - 8)) == 4]
        for x, z in ring:
            self.assertTrue(grid[(x, 1, z)] == "neroruins:arc_grate" or grid[(x, 2, z)] != AIR)

    # -- gates and the arena

    def test_gates(self):
        for name, (x, z), is_open in (("entry", (8, 8), "true"), ("boss", (16, 29), "false")):
            grid = self.grids[name]
            core = full_blocks(self.specs[name])[(x, 0, z)]
            self.assertEqual({"id": "neroruins:precursor_gate_core",
                              "properties": {"facing": "north", "open": is_open}}, core)
            ring = {(x + dx, y, z) for dx in range(-2, 3) for y in range(5) if abs(dx) == 2 or y in (0, 4)}
            self.assertEqual(ring - {(x, 0, z)}, set(find(grid, "precursor_gate_frame")))
            self.assertEqual({AIR}, {grid[pos] for pos in gate_opening(grid)})
            seen = walk(grid, (8, 1, 2))
            for dx in (-1, 0, 1):
                self.assertIn((x + dx, 1, z - 1), seen)
        for name in set(self.grids) - {"entry", "boss"}:
            self.assertEqual([], find(self.grids[name], "precursor_gate_core"))

    def test_the_warden_can_reach_everywhere_in_its_arena(self):
        grid = self.grids["boss"]

        def fits(x, z):  # 1.8 wide and 3.4 tall: two by two columns, four high.
            return all(grid[(x + dx, y, z + dz)] == AIR for dx in (0, 1) for dz in (0, 1) for y in range(1, 5))

        def reached():
            seen = {(16, 16)}
            queue = deque(seen)
            while queue:
                x, z = queue.popleft()
                for nxt in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)):
                    if nxt not in seen and fits(*nxt):
                        seen.add(nxt)
                        queue.append(nxt)
            return {(x + dx, z + dz) for x, z in seen for dx in (0, 1) for dz in (0, 1)}

        self.assertTrue(fits(16, 16))
        arena = {(x, z) for x in range(33) for z in range(33) if (x - 16) ** 2 + (z - 16) ** 2 <= 144}
        blocked = {(x, z) for x, z in arena if grid[(x, 1, z)] != AIR}
        self.assertLessEqual(len(blocked), 24, "a few pillars and the dais's edge")
        self.assertEqual(set(), arena - blocked - reached())
        self.assertEqual(set(), {cell for _, lane in doorways(BOSS) for cell in lane} - reached())
        for x, z in arena:
            if (x - 16) ** 2 + (z - 16) ** 2 <= 49:
                self.assertEqual({AIR}, {grid[(x, y, z)] for y in range(1, 8)})
        self.assertEqual([16, 2, 3], self.specs["boss"]["vaults"][0]["pos"])

    # -- loot

    def expected_rolls(self, table):
        def mean(rolls):
            return rolls if isinstance(rolls, int) else (rolls["min"] + rolls["max"]) / 2
        out = {}
        for pool in table["pools"]:
            entry = pool["entries"][0]
            amount = entry.get("functions", [{}])[0].get("count", 1)
            out[entry.get("value", entry.get("name"))] = mean(pool["rolls"]) * mean(amount)
        return out

    def test_loot_rises_with_tier_and_the_boss_pays_better(self):
        tables = layout.loot_tables()
        worth = {"neroruins:tier/1": 1, "neroruins:tier/2": 2, "neroruins:tier/3": 5, "neroruins:tier/4": 9,
                 "neroruins:chests/sealed_site_shard": 1, layout.ALLOY: .5, layout.CRYSTAL_SHARD: 1,
                 layout.STARSTEEL: 2}
        value = lambda kind, tier: sum(worth[k] * n for k, n in self.expected_rolls(
            tables[f"chests/sealed_site_{kind}_t{tier}"]).items())
        for kind in ("side", "boss"):
            values = [value(kind, tier) for tier in range(1, 6)]
            self.assertEqual(sorted(set(values)), values)
        for tier in range(1, 6):
            self.assertGreater(value("boss", tier), value("side", tier))
            shards = tables[f"chests/sealed_site_boss_t{tier}"]["pools"][0]
            self.assertEqual("neroruins:chests/sealed_site_shard", shards["entries"][0]["value"])
            self.assertEqual((1, tier + 1), (shards["rolls"]["min"], shards["rolls"]["max"]))

    def test_vault_rolls_always_fit_a_reservation(self):
        for name, table in layout.loot_tables().items():
            if "_t" in name:
                stacks = 0
                for pool in table["pools"]:
                    rolls = pool["rolls"] if isinstance(pool["rolls"], int) else pool["rolls"]["max"]
                    # The largest shared tier table gives six stacks.
                    nested = "tier/" in pool["entries"][0].get("value", "")
                    stacks += rolls * (6 if nested else 1)
                self.assertLess(stacks, MAX_STACKS - 8, name)

    def test_no_table_names_a_relic_and_every_reference_exists(self):
        data = ROOT / "common/src/main/resources/data/neroruins"
        relics = json.loads((data / "tags/item/relics.json").read_text("utf-8"))["values"]
        for name, table in layout.loot_tables().items():
            text = json.dumps(table)
            for relic in relics:
                self.assertNotIn(relic, text)
            for ref in re.findall(r'"value": "neroruins:([^"]+)"', text):
                self.assertTrue((data / "loot_table" / (ref + ".json")).is_file(), ref)
            for ref in re.findall(r'neroruins:loot/([a-z_]+)', text):
                self.assertTrue((data / "tags/item/loot" / (ref + ".json")).is_file(), ref)


if __name__ == "__main__":
    unittest.main()
