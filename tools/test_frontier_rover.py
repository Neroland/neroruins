import gzip
import json
import unittest

from build_templates import ROOT, build_template
from gen_assets import RESOURCES, generated_assets

DATA = ROOT / "common/src/main/resources/data/neroruins"
ASSETS = ROOT / "common/src/main/resources/assets/neroruins"


class FrontierRoverTest(unittest.TestCase):
    def test_generated_assets_match_shipped_files(self):
        for relative_path, content in generated_assets():
            with self.subTest(path=relative_path):
                self.assertEqual(content, (RESOURCES / relative_path).read_bytes())

    def test_rover_is_mars_only_and_has_a_locate_tag(self):
        structure = json.loads((DATA / "worldgen/structure/frontier_rover.json").read_text())
        self.assertEqual("neroruins:frontier_rover", structure["type"])
        self.assertEqual("#neroruins:has_structure/survey_lab", structure["biomes"])
        self.assertEqual(structure["biomes"], structure["layout"]["biomes"])
        self.assertEqual("neroruins:frontier_rover", structure["layout"]["start_pool"])
        # Depth zero returns before writing the start piece in Minecraft 26.3.
        self.assertEqual(1, structure["layout"]["size"])
        biomes = json.loads((DATA / "tags/worldgen/biome/has_structure/survey_lab.json").read_text())
        self.assertTrue(all(row["id"].startswith("nerospace:mars_") and not row["required"]
                            for row in biomes["values"]))
        tag = json.loads((DATA / "tags/worldgen/structure/frontier_rovers.json").read_text())
        self.assertEqual(["neroruins:frontier_rover"], tag["values"])

    def test_rover_template_contains_accessible_vault_with_guaranteed_black_box(self):
        spec, = json.loads((ROOT / "tools/templates/frontier_rover.json").read_text())["templates"]
        self.assertFalse(spec.get("connectors"), "The wreck must remain a single piece at Jigsaw depth one.")
        vault, = spec["vaults"]
        self.assertFalse(vault["puzzle"])
        self.assertEqual("neroruins:chests/frontier_rover", vault["loot_table"])
        self.assertEqual(gzip.decompress(build_template(spec)),
                         gzip.decompress((DATA / "structure/frontier_rover.nbt").read_bytes()))
        pool, = json.loads((DATA / "loot_table/chests/frontier_rover.json").read_text())["pools"]
        self.assertEqual(1, pool["rolls"])
        self.assertEqual([{"type": "minecraft:item", "name": "neroruins:rover_black_box"}], pool["entries"])

    def test_every_panel_state_has_a_model_and_each_boot_stage_has_a_texture(self):
        variants = json.loads((ASSETS / "blockstates/vault_cache.json").read_text())["variants"]
        self.assertEqual(10, len(variants))
        for sealed in ("true", "false"):
            for frame in range(5):
                model = variants[f"sealed={sealed},recovery_light={frame}"]["model"]
                rel = model.split(":", 1)[1]
                self.assertTrue((ASSETS / f"models/{rel}.json").is_file())
                if sealed == "false" and frame:
                    self.assertTrue((ASSETS / f"textures/{rel}.png").is_file())
