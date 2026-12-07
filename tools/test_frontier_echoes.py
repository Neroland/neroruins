"""Check the floor layout in each shipped Martian Citadel Sample Vault room."""
from collections import deque
import unittest

from test_survey_lab import SPECS, block_id, blocks_of


class FrontierEchoesTest(unittest.TestCase):
    def test_each_sample_vault_has_visible_top_and_a_seven_step_route(self):
        tested = 0
        for spec in SPECS.values():
            for vault in spec.get("vaults", []):
                if vault["loot_table"] != "neroruins:chests/survey_lab_sample_vault":
                    continue
                with self.subTest(template=spec["name"]):
                    x, y, z = vault["pos"]
                    blocks = blocks_of(spec)
                    self.assertEqual("minecraft:air", block_id(blocks.get((x, y + 1, z))))
                    queue = deque([(x, z, 0)])
                    seen = {(x, z)}
                    farthest = 0
                    while queue:
                        a, b, steps = queue.popleft()
                        farthest = max(farthest, steps)
                        if steps == 7:
                            break
                        for i, j in ((a, b - 1), (a + 1, b), (a, b + 1), (a - 1, b)):
                            if (i, j) in seen:
                                continue
                            feet, head, floor = (block_id(blocks.get((i, y + dy, j))) for dy in (0, 1, -1))
                            if feet == head == "minecraft:air" and floor in {
                                "neroruins:survey_hull", "neroruins:reinforced_survey_hull",
                                "neroruins:lattice_floor", "neroruins:reinforced_lattice_floor",
                            }:
                                queue.append((i, j, steps + 1))
                                seen.add((i, j))
                    self.assertEqual(7, farthest)
                tested += 1
        self.assertEqual(3, tested)
