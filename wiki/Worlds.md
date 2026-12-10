# Ruins by world

Every Nerospace world has a headline ruin and a set of smaller ruins, and every ruin takes on the look of
the world it stands on. Nerospace is optional: without it only the Earth bunker generates (and the
Halcyon Ark in vanilla void worlds).

## What generates where

| World | Headline ruin | Generic ruins |
| --- | --- | --- |
| Luna | Halcyon Ark severed section | yes |
| Mars | Survey Lab citadel and the rover wreck | yes |
| Cindara | the *Meridian* (Crash Site citadel) and a Lattice Temple complex | yes |
| Glacira | Colony Field citadel and a Survey Lab complex | yes |
| Greenxertz | Colony Field complex and a Survey Lab complex | yes |
| Nyxara | Lattice Citadel and a Lattice Temple complex | yes |
| Mercury | Survey Lab complex | yes |
| Venus | Lattice Temple complex | yes |
| Jupiter | Survey Lab complex | yes |
| Saturn | Lattice Temple complex | yes |
| Uranus | Survey Lab complex | yes |
| Neptune | Lattice Temple complex | yes |
| Pluto | the Origin Vault | yes |
| Europa | Colony Field citadel | yes |
| Titan | Survey Lab complex | yes |
| Ganymede | Lattice Temple complex | yes |
| Callisto | Survey Lab complex | yes |
| Station | the Halcyon Ark | no |

**Generic ruins** are the ones that can appear on any moon or planet: Survey Bunkers, Crash Site haulers
and pods, Lattice wayshrines, Survey Lab outposts and Colony Field outposts. They follow Neroland Core's
shared space biome tags, so they reach a world only when Nerospace lists that world's biomes there. The
Station is an open void with no ground, so only the Ark generates there.

Some notes:

- The headline ruins of Luna, Mars, Cindara, Nyxara, Europa, Titan and Pluto are the stops of the
  [Precursor Trail](Precursor-Trail.md); the rover wreck (Mars) and the Origin Vault (Pluto, in place of a
  Lattice Temple complex) exist for it.

- The Lattice Temple complexes away from Nyxara are the log-free kind first found on Cindara; the story
  chapters stay on their home worlds.
- Europa's citadel is the Glacira citadel in frost dress, with the same chapter of logs and the same relic
  socket.
- Headline ruins avoid sea biomes such as Europa's abyss and Titan's methane seas.
- Gas giants (Jupiter, Saturn, Uranus and Neptune) are walked on as a solid crust, so they get ground ruins
  like any other world.

## A world's look

When a ruin is placed, its plain stone and soil blocks are swapped for the host world's own blocks: lunar
basalt and regolith on Luna, martian sandstone and red sand on Mars, ashstone on Cindara, permafrost and
cryo ice on Glacira, and so on for all eighteen worlds. Stairs, slabs and walls are swapped only for a block
of the same shape, and a block's facing and other settings carry over.

Only bare stone and soil change. NeroRuins' own blocks (hull plating, Latticework, puzzle and guardian
blocks, vaults, terminals) never change, and neither do chests, containers or block entities. A world whose
mod is not installed keeps the ruin's default look.

The [gallery](Commands.md) uses the same rule, so a gallery built on another world shows that world's look.

## Host palettes for pack makers

Palettes are data. Each file sits in `data/<namespace>/neroruins/host_palettes/<name>.json`:

```json
{
  "dimension": "nerospace:mars",
  "blocks": {
    "minecraft:polished_andesite": "nerospace:martian_sandstone",
    "minecraft:gravel": ["nerospace:missing_block", "minecraft:red_sand"]
  }
}
```

- `dimension` is the world the palette applies to.
- Each entry maps a source block to one target, or to a list of candidates; the first registered one wins.
  An entry whose source or targets are all unregistered is ignored.
- A target must have the same shape as its source (a stair for a stair, a slab for a slab, a wall for a
  wall). Air, structure blocks, jigsaws, barriers, bedrock and any `neroruins:` block are refused; a refused
  entry is skipped and the rest of the file still loads.
- Several files may name the same world. They are read in order of their ids, and a later file's entry for
  the same source block wins, so a data pack can override one block without copying the whole palette.
- At most 64 entries per file and 4 candidates per entry.
