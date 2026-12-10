"""Authoring script for the Precursor Trail's structures and data. Writes, deterministically:

* tools/templates/precursor_trail.json - the Mars rover distress wreck, the Pluto Precursor Origin Vault, and the
  overlays that seat an Atmosphere Core beside the Starlog vault of every headline ruin on the trail;
* the two structures' worldgen files (structure, structure set, template pool, biome tag);
* the trail loot tables (the two vault tables and tier/host, with its 26.3 overlay).

Run from the repository root: python3 tools/precursor_trail_layout.py . (or with --check to report drift),
then regenerate the structure NBT with python3 tools/build_templates.py.
"""
import json
import sys
from pathlib import Path

NS = "neroruins:"
ROOT = Path(__file__).resolve().parent.parent
SPEC = ROOT / "tools" / "templates" / "precursor_trail.json"
DATA = ROOT / "common" / "src" / "main" / "resources" / "data" / "neroruins"
DATA_263 = ROOT / "common" / "src" / "main" / "resources-26.3" / "data" / "neroruins"

AIR = "minecraft:air"
HULL = NS + "survey_hull"
RUST = NS + "rusted_survey_hull"
R_RUST = NS + "reinforced_rusted_survey_hull"
LATTICE = NS + "latticework"
R_LATTICE = NS + "reinforced_latticework"
R_FLOOR = NS + "reinforced_lattice_floor"
FLOOR = NS + "lattice_floor"
GLYPH = NS + "glyph_stone"
PLATE = NS + "ballast_plate"

# The headline ruins on the trail: the structure id and loot table of the vault that holds each world's Starlog.
# Mirrors za.co.neroland.neroruins.trail.TrailWorld (TrailLayoutTest keeps the two in step).
HEADLINES = [
    ("luna", NS + "halcyon_ark_luna", NS + "chests/halcyon_ark_vault"),
    ("mars", NS + "rover_wreck", NS + "chests/rover_wreck"),
    ("cindara", NS + "crash_site_meridian", NS + "chests/crash_site_keystone"),
    ("nyxara", NS + "lattice_temple", NS + "chests/lattice_temple_sanctum"),
    ("europa", NS + "colony_field_citadel", NS + "chests/colony_field_reliquary"),
    ("titan", NS + "survey_lab_complex", NS + "chests/survey_lab_vault"),
    ("pluto", NS + "origin_vault", NS + "chests/origin_vault"),
]

# Host-world flavour rolled by tier/host on each trail world (all optional Nerospace items), plus a vanilla
# fallback so the pool never depends on a tag alone.
HOST_FALLBACK = {
    "luna": "minecraft:glowstone_dust", "mars": "minecraft:red_sand", "cindara": "minecraft:magma_cream",
    "nyxara": "minecraft:amethyst_shard", "europa": "minecraft:packed_ice", "titan": "minecraft:slime_ball",
    "pluto": "minecraft:blue_ice",
}


class Room:
    """A block map with box helpers, turned into template fills (one fill per run along x)."""

    def __init__(self, size):
        self.size = size
        self.blocks = {}

    def box(self, a, b, block):
        for x in range(a[0], b[0] + 1):
            for y in range(a[1], b[1] + 1):
                for z in range(a[2], b[2] + 1):
                    self.blocks[(x, y, z)] = block

    def shell(self, a, b, block):
        """The walls of a box (not floor or ceiling)."""
        for x in range(a[0], b[0] + 1):
            for y in range(a[1], b[1] + 1):
                for z in range(a[2], b[2] + 1):
                    if x in (a[0], b[0]) or z in (a[2], b[2]):
                        self.blocks[(x, y, z)] = block

    def set(self, pos, block):
        self.blocks[tuple(pos)] = block

    def fills(self):
        out = []
        key = lambda block: json.dumps(block, sort_keys=True)
        for y in range(self.size[1]):
            for z in range(self.size[2]):
                x = 0
                while x < self.size[0]:
                    block = self.blocks.get((x, y, z))
                    if block is None:
                        x += 1
                        continue
                    end = x
                    while end + 1 < self.size[0] and (end + 1, y, z) in self.blocks \
                            and key(self.blocks[(end + 1, y, z)]) == key(block):
                        end += 1
                    out.append({"from": [x, y, z], "to": [end, y, z], "block": block})
                    x = end + 1
        return out


def rover_wreck():
    """A Halcyon crew rover, half-buried and tipped, its cargo bay torn open and its distress mast still lit."""
    r = Room([15, 10, 13])
    # Buried foundation and the chassis deck.
    r.box((2, 0, 3), (12, 0, 9), RUST)
    r.box((2, 1, 3), (12, 1, 9), RUST)
    for z in (3, 6, 9):  # six wheels, one sunk
        r.box((1, 1, z - 1 if z == 9 else z), (1, 2, z if z == 9 else z + 1), "minecraft:blackstone")
        r.box((13, 1, z - 1 if z == 9 else z), (13, 1, z if z == 9 else z + 1), "minecraft:blackstone")
        r.set((13, 2, z), "minecraft:polished_blackstone")
    # Cab: hull walls, a cracked windscreen, a roof.
    r.box((3, 2, 4), (6, 4, 8), AIR)
    r.shell((2, 2, 3), (7, 4, 9), HULL)
    r.box((2, 3, 4), (2, 3, 8), "minecraft:tinted_glass")
    r.set((2, 3, 6), "minecraft:orange_stained_glass")
    r.box((2, 5, 3), (7, 5, 9), HULL)
    r.set((7, 3, 6), AIR)  # the hatch into the bay
    r.set((7, 2, 6), AIR)
    # Cargo bay: a reinforced frame, its rear wall torn away.
    r.box((8, 2, 4), (11, 5, 8), AIR)
    r.shell((7, 2, 3), (12, 5, 9), R_RUST)
    r.box((12, 2, 5), (12, 4, 7), AIR)
    r.box((7, 6, 3), (12, 6, 9), R_RUST)
    r.box((10, 6, 4), (11, 6, 5), AIR)  # a gash in the roof
    # The distress mast above the cab, still glowing.
    r.box((4, 6, 6), (4, 8, 6), "minecraft:iron_bars")
    r.set((4, 9, 6), "minecraft:sea_lantern")
    r.set((5, 6, 6), "minecraft:lightning_rod")
    # Scattered debris along the skid.
    for pos, block in (((0, 1, 11), RUST), ((3, 1, 11), HULL), ((6, 1, 12), RUST), ((9, 1, 11), "minecraft:cut_copper"),
                       ((12, 1, 12), RUST), ((14, 1, 10), HULL), ((5, 1, 10), "minecraft:chain")):
        r.set(pos, block)
    # The bay's ballast lock: load the plates to open the vault.
    for pos in ((8, 2, 4), (8, 2, 8), (11, 2, 4)):
        r.set(pos, PLATE)
    return {
        "name": "rover_wreck_a",
        "size": r.size,
        "fills": r.fills(),
        "containers": [{"pos": [3, 2, 4], "loot_table": NS + "chests/crash_site_cabin"}],
        "vaults": [{"pos": [10, 2, 6], "loot_table": NS + "chests/rover_wreck", "structure": NS + "rover_wreck"}],
        "terminals": [{"pos": [4, 2, 8], "log_id": NS + "mars.4", "facing": "south"}],
        "atmosphere_cores": [[11, 2, 8]],
    }


def origin_vault():
    """The Precursor Origin Vault: a sealed lattice hall, guarded, with the last Starlog in its inner sanctum."""
    r = Room([25, 14, 25])
    r.box((0, 0, 0), (24, 0, 24), R_FLOOR)
    r.box((1, 1, 1), (23, 10, 23), AIR)
    r.shell((0, 1, 0), (24, 10, 24), R_LATTICE)
    r.box((11, 1, 0), (13, 4, 0), AIR)  # the south gate
    r.box((10, 5, 0), (14, 5, 0), GLYPH)
    r.box((0, 11, 0), (24, 11, 24), R_FLOOR)
    # Crown: a lattice ring with lights.
    r.shell((2, 12, 2), (22, 12, 22), LATTICE)
    for pos in ((2, 13, 2), (22, 13, 2), (2, 13, 22), (22, 13, 22)):
        r.set(pos, "minecraft:sea_lantern")
    # Pillars, glyph bands and ceiling lights in the outer hall.
    for x, z in ((5, 5), (5, 19), (19, 5), (19, 19)):
        r.box((x, 1, z), (x, 10, z), LATTICE)
        r.set((x, 6, z), GLYPH)
    for x in (4, 12, 20):
        for z in (4, 12, 20):
            if (x, z) != (12, 12):
                r.set((x, 10, z), "minecraft:sea_lantern")
    r.box((1, 3, 1), (1, 3, 23), GLYPH)
    r.box((23, 3, 1), (23, 3, 23), GLYPH)
    # The inner sanctum: reinforced ring, one doorway facing the gate.
    r.shell((8, 1, 13), (16, 6, 21), R_LATTICE)
    r.box((8, 7, 13), (16, 7, 21), R_FLOOR)
    r.box((11, 1, 13), (13, 3, 13), AIR)
    r.box((9, 1, 14), (15, 6, 20), AIR)
    r.set((12, 6, 17), "minecraft:sea_lantern")
    r.box((9, 4, 21), (15, 4, 21), GLYPH)
    for pos in ((10, 1, 16), (14, 1, 16), (12, 1, 15)):
        r.set(pos, PLATE)
    return {
        "name": "origin_vault_hall",
        "size": r.size,
        "fills": r.fills(),
        "vaults": [{"pos": [12, 1, 19], "loot_table": NS + "chests/origin_vault", "structure": NS + "origin_vault"}],
        "spawners": [{"pos": [6, 1, 12], "table": NS + "lattice_temple", "tier": 3},
                     {"pos": [18, 1, 12], "table": NS + "lattice_temple", "tier": 3}],
        "terminals": [{"pos": [14, 1, 20], "log_id": NS + "lattice.6", "facing": "north"}],
        "atmosphere_cores": [[10, 1, 20]],
    }


# ---- Atmosphere Core overlays for the existing headline ruins ----------------------------------------------

def block_map(spec):
    """Position -> block id for a template spec (later fills win; block entities occupy their cells)."""
    blocks = {}
    for fill in spec.get("fills", []):
        block = fill["block"]["id"] if isinstance(fill["block"], dict) else fill["block"]
        a, b = fill["from"], fill["to"]
        for x in range(a[0], b[0] + 1):
            for y in range(a[1], b[1] + 1):
                for z in range(a[2], b[2] + 1):
                    blocks[(x, y, z)] = block
    for key in ("containers", "vaults", "spawners", "terminals", "connectors"):
        for entry in spec.get(key, []):
            blocks[tuple(entry["pos"])] = "entity"
    for pos in spec.get("atmosphere_cores", []):
        blocks[tuple(pos)] = "entity"
    return blocks


def is_air(block):
    return block is None or block == AIR


def core_cell(spec, vault):
    """A floor cell beside the vault for the core: open, on solid ground, with headroom, hugging the most walls,
    nearest first. Deterministic. Never in a one-wide passage and never touching another block entity. Cells the
    template explicitly clears are preferred to cells it leaves to the terrain."""
    blocks = block_map(spec)
    size = spec["size"]
    vx, vy, vz = vault
    best = None
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            x, z = vx + dx, vz + dz
            if (dx == 0 and dz == 0) or not (0 <= x < size[0] and 0 <= z < size[2]) or not 1 <= vy < size[1] - 1:
                continue
            here, below, above = blocks.get((x, vy, z)), blocks.get((x, vy - 1, z)), blocks.get((x, vy + 1, z))
            if not is_air(here) or is_air(below) or below == "entity" or not is_air(above):
                continue
            sides = [blocks.get((x + ox, vy, z + oz)) for ox, oz in ((1, 0), (-1, 0), (0, 1), (0, -1))]
            if "entity" in sides:
                continue
            solid = [not is_air(side) for side in sides]
            if (solid[2] and solid[3] and not solid[0] and not solid[1]) or \
                    (solid[0] and solid[1] and not solid[2] and not solid[3]):
                continue  # a one-wide passage: keep it clear
            explicit = 0 if (x, vy, z) in blocks else 1
            rank = (explicit, -sum(solid), max(abs(dx), abs(dz)), abs(dx) + abs(dz), dx, dz)
            if best is None or rank < best[0]:
                best = (rank, [x, vy, z])
    if best is None:
        raise ValueError("no cell for an Atmosphere Core beside " + spec["name"])
    return best[1]


def overlays():
    specs = []
    for path in sorted((ROOT / "tools" / "templates").glob("*.json")):
        if path == SPEC:
            continue
        specs.extend(json.loads(path.read_text(encoding="utf-8")).get("templates", []))
    out = []
    for world, structure, table in HEADLINES:
        for spec in specs:
            vaults = [v for v in spec.get("vaults", []) if v["structure"] == structure and v["loot_table"] == table]
            if vaults:
                out.append({"template": spec["name"], "atmosphere_cores": [core_cell(spec, vaults[0]["pos"])]})
    return out


# ---- worldgen and loot -----------------------------------------------------------------------------------

def jigsaw(biomes, pool, start_height):
    return {"biomes": "#neroruins:has_structure/" + biomes, "spawn_overrides": {}, "step": "surface_structures",
            "terrain_adaptation": "none", "max_distance_from_center": 48,
            "project_start_to_heightmap": "WORLD_SURFACE_WG", "size": 1,
            "start_height": {"absolute": start_height}, "start_pool": NS + pool, "use_expansion_hack": False}


def hub(name, family, size_class, pool, start_height, ground):
    return {"type": "neroruins:complex_hub", "biomes": "#neroruins:has_structure/" + name, "spawn_overrides": {},
            "step": "surface_structures", "terrain_adaptation": "none", "family": family, "size_class": size_class,
            "layouts": [{"weight": 1, "layout": jigsaw(name, pool, start_height)}], "ground_check": ground}


def pool(template, processors):
    return {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
        "element_type": "minecraft:single_pool_element", "location": NS + template,
        "processors": NS + processors, "projection": "rigid"}}]}


def structure_set(name, spacing, separation, salt):
    return {"structures": [{"structure": NS + name, "weight": 1}],
            "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation,
                          "salt": salt}}


def biomes(world, names):
    ids = [f"nerospace:{world}_{n}" for n in names] + [f"nerospace:terraformed_{world}_{n}"
                                                       for n in ("hydrated", "living", "rooted")]
    return {"replace": False, "values": [{"id": i, "required": False} for i in ids]}


def tiers(*pools_):
    return {"type": "minecraft:chest", "pools": [
        {"rolls": rolls, "entries": [{"type": "minecraft:loot_table", "value": NS + "tier/" + str(t)}]}
        for t, rolls in pools_]}


def host_table(new_format):
    """Host-world flavour: one pool per trail world, each only in that world's dimension. A Starlog Shard sits in
    every pool, so ruins on the Nerospace worlds of the trail turn up shards."""
    pools = []
    for world, _, _ in HEADLINES:
        condition = {"predicate": {"dimension": "nerospace:" + world}}
        tag = ({"type": "minecraft:tag", "items": "#neroruins:loot/host_" + world, "expand": True, "weight": 6}
               if new_format else
               {"type": "minecraft:tag", "name": "neroruins:loot/host_" + world, "expand": True, "weight": 6})
        entry = {"rolls": 1, "entries": [
            tag,
            {"type": "minecraft:item", "name": HOST_FALLBACK[world], "weight": 3},
            {"type": "minecraft:item", "name": NS + "starlog_shard", "weight": 1}]}
        if new_format:
            entry["condition"] = dict(condition, type="minecraft:location_check")
        else:
            entry["conditions"] = [dict(condition, condition="minecraft:location_check")]
        pools.append(entry)
    return {"type": "minecraft:chest", "pools": pools}


def files():
    out = {}
    out[SPEC] = {"templates": [rover_wreck(), origin_vault()], "overlays": overlays()}
    ground = {"radius": 8, "max_height_delta": 3, "require_dry": True, "min_depth": 6, "headroom": 10}
    out[DATA / "worldgen/structure/rover_wreck.json"] = hub("rover_wreck", "crash_site", "outpost",
                                                           "rover_wreck_hulls", -1, ground)
    out[DATA / "worldgen/structure/origin_vault.json"] = hub(
        "origin_vault", "lattice_temple", "citadel", "origin_vault_halls", -1,
        {"radius": 13, "max_height_delta": 4, "require_dry": True, "min_depth": 8, "headroom": 16})
    out[DATA / "worldgen/structure_set/rover_wreck.json"] = structure_set("rover_wreck", 40, 16, 1716320417)
    out[DATA / "worldgen/structure_set/origin_vault.json"] = structure_set("origin_vault", 56, 24, 1716320453)
    out[DATA / "worldgen/template_pool/rover_wreck_hulls.json"] = pool("rover_wreck_a", "crash_site_weathering")
    out[DATA / "worldgen/template_pool/origin_vault_halls.json"] = pool("origin_vault_hall", "lattice_temple")
    out[DATA / "tags/worldgen/biome/has_structure/rover_wreck.json"] = biomes("mars", ("canyons", "dunes", "polar"))
    out[DATA / "tags/worldgen/biome/has_structure/origin_vault.json"] = biomes(
        "pluto", ("highlands", "lowlands", "plains", "rifts"))
    out[DATA / "loot_table/chests/rover_wreck.json"] = tiers((1, 2), (2, 1), (3, 1))
    out[DATA / "loot_table/chests/origin_vault.json"] = tiers((2, 2), (3, 2), (4, 1))
    out[DATA / "loot_table/tier/host.json"] = host_table(False)
    out[DATA_263 / "loot_table/tier/host.json"] = host_table(True)
    return out


def render(data):
    return json.dumps(data, indent=2) + "\n"


def main(argv):
    check = "--check" in argv
    drift = []
    for path, data in files().items():
        text = render(data)
        if check:
            if not path.exists() or path.read_text(encoding="utf-8") != text:
                drift.append(str(path.relative_to(ROOT)))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text, encoding="utf-8")
    if drift:
        print("Out of date (run python3 tools/precursor_trail_layout.py .):\n  " + "\n  ".join(drift))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
