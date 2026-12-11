# Create Compatibility

NeroRuins ships one optional block tag for the [Create](https://github.com/Creators-of-Create/Create) mod. It is
plain data: NeroRuins does not depend on Create, and the tag loads only when Create is installed. Without Create
it is skipped silently.

Create itself is available for **Forge 1.20.1**, **Fabric 1.20.1** (Create Fabric) and **NeoForge 1.21.1**, so the
tag works on those three versions of NeroRuins. NeroRuins adds no Create recipes.

## Contraptions

These blocks are tagged `create:non_movable`, so a Create contraption leaves them where the ruin put them:

- **Vault Cache**: each player's claim is recorded against the cache's place in the world. A moved cache would
  look like a new one and could be claimed again. See [Vaults and loot](Vaults-and-Loot.md).
- **Puzzle fixtures**: Sealed Door, Glyph Lock, Glyph Clue, Precursor Conduit, Precursor Conduit Source,
  Precursor Conduit Lock, Resonance Pylon, Tuning Crystal, Card Reader, Relic Socket and Ballast Plate. Each puzzle's answer comes from the world
  seed and the block's position, and a solved lock opens the doors and vault around it, so the pieces only work
  in their own room. See [Puzzles](Puzzles.md).
- **Ruin Spawner**: its guardian budget belongs to its structure, and a Lattice Temple counts as cleared only when
  the spawners inside it are spent. See [Guardians](Guardians.md).
- **Reinforced Survey Hull, Reinforced Rusted Survey Hull, Reinforced Latticework and Reinforced Lattice Floor**:
  the unbreakable shell that keeps a sealed room sealed until its puzzle is solved.

All of these are already unbreakable in survival; the tag keeps a contraption from doing what a pickaxe cannot.
Every other NeroRuins block can ride a contraption as usual.
