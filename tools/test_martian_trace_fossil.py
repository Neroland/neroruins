import json
import unittest

from gen_assets import ASSETS, FOSSIL_LOOT, OVERLAY_26_3, RESOURCES, fossil_display_assets, generated_overlay_assets

NAME = "martian_trace_fossil"
ID = f"neroruins:{NAME}"


class MartianTraceFossilAssetsTest(unittest.TestCase):
    def test_display_has_all_facing_models_and_consistent_item_models(self):
        outputs = dict(fossil_display_assets())
        states = json.loads(outputs[ASSETS / f"blockstates/{NAME}.json"])["variants"]
        self.assertEqual({"facing=north": 0, "facing=east": 90,
                          "facing=south": 180, "facing=west": 270},
                         {direction: entry.get("y", 0) for direction, entry in states.items()})
        self.assertEqual({f"neroruins:block/{NAME}"}, {entry["model"] for entry in states.values()})
        model = json.loads(outputs[ASSETS / f"models/block/{NAME}.json"])
        self.assertEqual(1, sum(
            face["texture"] == "#sample"
            for element in model["elements"] for face in element["faces"].values()))
        for texture in model["textures"].values():
            asset = ASSETS / f"textures/{texture.split(':', 1)[1]}.png"
            self.assertTrue(outputs[asset].startswith(b"\x89PNG\r\n\x1a\n"))
        modern_item = json.loads(outputs[ASSETS / f"items/{NAME}.json"])
        self.assertEqual(f"neroruins:item/{NAME}", modern_item["model"]["model"])
        item_model = json.loads(outputs[ASSETS / f"models/item/{NAME}.json"])
        self.assertEqual(f"neroruins:block/{NAME}", item_model["parent"])

    def test_fossil_drops_one_display_block_and_all_outputs_are_current(self):
        outputs = dict(fossil_display_assets())
        table = next(json.loads(data) for path, data in outputs.items() if "loot_table" in path.parts)
        pool, = table["pools"]
        self.assertEqual(1, pool["rolls"])
        self.assertEqual([{"type": "minecraft:item", "name": ID}], pool["entries"])
        for path, content in outputs.items():
            self.assertEqual(content, (RESOURCES / path).read_bytes(), str(path))

    def test_26_3_loot_overlay_keeps_the_drop_and_uses_modern_explosion_condition(self):
        overlay = dict(generated_overlay_assets())[FOSSIL_LOOT]
        self.assertEqual(overlay, (OVERLAY_26_3 / FOSSIL_LOOT).read_bytes())
        pool, = json.loads(overlay)["pools"]
        self.assertEqual({"type": "minecraft:survives_explosion"}, pool["condition"])
        self.assertNotIn("conditions", pool)
        self.assertEqual(1, pool["rolls"])
        self.assertEqual([{"type": "minecraft:item", "name": ID}], pool["entries"])


if __name__ == "__main__":
    unittest.main()
