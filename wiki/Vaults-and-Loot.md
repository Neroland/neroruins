# Vaults and loot

## Vault Caches

A Vault Cache rolls its loot **for you, at the moment you claim it**, so a late arrival gets the same chance
as the first explorer (in the default `per_player` mode; see [Puzzles](Puzzles.md#vault-modes)).

- Open the cache and choose **Claim rewards**.
- If the roll does not fit in your inventory, it is **held for you**: the exact items are kept and delivered
  the next time you claim with enough room. Claiming again never rerolls.
- A cache behind a puzzle stays sealed (and looks sealed) until its puzzle is solved. Vault Caches cannot
  be broken in survival.

## Loot tiers

Ruin containers draw from five tiers. Families mix them by room: salvage in outer rooms, better tiers in
vaults.

| Tier | Contents |
| --- | --- |
| 0 — Salvage | scrap metal and circuitry, iron, redstone, Survey Hull |
| 1 — Supplies | food, medical and oxygen supplies, seeds, colony goods; rarely an **Expedition Map** |
| 2 — Components | machine, storage and power components, Nero alloy plates; rarely a **Ruin Scanner** |
| 3 — Schematics and keycards | **keycards**, currency, faction and event tokens, rare exotics, void crystal, starsteel, diamonds |
| 4 — Relics | a chance at one of the nine relics, plus void crystal, diamonds or starsteel |

**Items from other Neroland mods** (Nerospace, Nerotech, NeroLogistics, NeroEconomy, NeroCreatures and
others) appear only when those mods are installed. Without them, NeroRuins, Neroland Core and vanilla items
fill the same slots, and nothing is ever missing.

## Relics

Nine named relics, one per chapter of the story. They are trophies, keys for **relic sockets** (the socket
gives the relic back) and give a small effect while held in either hand. Effects do not stack.

| Relic | While held |
| --- | --- |
| Surveyor's Compass | Points toward the nearest ruin you have not entered yet |
| Pale Survey Lens | Night vision |
| Director's Seal | Luck |
| Field Recorder | Shows how many logs of your archive you have recorded |
| Meridian Keystone | Fire resistance |
| Reach Thermal Core | You do not freeze |
| Rootglass Vessel | Slow regeneration below half health |
| Twilight Prism | Nearby hostile creatures glow (for everyone) |
| Resonance Heart | Slowly repairs a worn item you are wearing or holding |

Some vaults always contain a specific relic — the one a nearby socket needs — so no ruin depends on a rare
drop. Relics cannot be sold through NeroEconomy.

Three more, the **Precursor relics** (Precursor Rebreather, Gravity Anchor and Origin Lodestar), come only
from the vaults of the [Precursor Trail](Precursor-Trail.md#precursor-relics) and are not part of the nine.

**Rolled relics** (Lattice Sigil, Resonant Idol and Warden's Splinter) are different again: each one has its own random
bonuses. You earn them by clearing [sealed sites](Sealed-Sites.md) and can change them at the
[Relic Bench](Relic-Bench.md).

### Relic drop rate: the shared balance lever

Tier-4 loot rolls its relic pool with a **base chance of 25%**, set in the loot table so data packs can
change it. The server setting **`loot.relicRarity`** (default `1.0`, range `0.25`–`4.0`) multiplies that
chance: `0.5` halves it, `2.0` doubles it (capped at 100%). The loot condition behind it is
`neroruins:relic_chance`, which other data packs can use too. Guaranteed relics in specific vaults are not
affected.

## Chart fragments (with NeroMaps)

With **NeroMaps** installed, a vault claim may also hold one **chart fragment** (`loot.chartFragmentChance`,
default `0.25`; `0` turns them off). It is part of the claim's roll, so it is held and delivered like the rest.

- Three fragments make a chart. Join all three at NeroMaps' Cartography Desk to read it: the chart marks
  another ruin as **Charted ruin** on your map and adds it to your waypoints. It shows where the ruin is, not
  the land around it.
- The charted ruin is another NeroRuins complex this world has **already generated**, of the same size as the
  vault's ruin or one size up (an outpost's vault charts an outpost or a complex, a complex's a complex or a
  citadel, a citadel's another citadel), and never the vault's own ruin. If the world knows no such ruin near the
  vault yet, no fragment drops.
- Every fragment of one ruin belongs to the same set. A vault always gives the same piece of its set, and
  different vaults give different pieces, so explore a few vaults to complete a chart.
- Fragments name no player and are never drawn from anyone's expedition record. Without NeroMaps there are no
  fragments, and NeroRuins does not need NeroMaps.

## The Precursor Trail (with Nerospace)

The vault of each trail world's headline ruin also holds that world's **Starlog**, and may hold a Precursor
relic; tier 2 and tier 3 loot on those worlds rolls one extra item from the world itself, sometimes a
**Starlog Shard**. These are part of the claim's roll like everything else. See
[The Precursor Trail](Precursor-Trail.md).

## Sealed site caches

![The Warden's cache](https://raw.githubusercontent.com/Neroland/neroruins/main/art/sites/cache_treasure.png)

The caches in a [sealed site](Sealed-Sites.md) work like any other Vault Cache and get better with the site's tier.

| Site tier | Side room cache | The Warden's cache |
| --- | --- | --- |
| 1 | 1 data shard, 1-2 Nero Alloy Plates, 1 supply, 1 component | 1-2 data shards, 2-4 plates, 1-2 Void Crystal Shards, 2 components, 1 schematic roll |
| 2 | 1-2 data shards, 2-3 plates, 1 supply, 2 components | 1-3 data shards, 3-5 plates, 2-3 Void Crystal Shards, 1 Starsteel Ingot, 2 components, 2 schematic rolls |
| 3 | 1-2 data shards, 3-4 plates, 2 components, 1 schematic roll | 1-4 data shards, 4-6 plates, 3-4 Void Crystal Shards, 1-2 Starsteel Ingots, 2 components, 2 schematic rolls, 1 relic roll |
| 4 | 1-3 data shards, 4-5 plates, 2 components, 2 schematic rolls | 1-5 data shards, 5-7 plates, 4-5 Void Crystal Shards, 2-3 Starsteel Ingots, 2 components, 3 schematic rolls, 1 relic roll |
| 5 | 1-3 data shards, 5-6 plates, 2 components, 3 schematic rolls | 1-6 data shards, 6-8 plates, 5-6 Void Crystal Shards, 2-4 Starsteel Ingots, 2 components, 3 schematic rolls, 2 relic rolls |

Supplies, components, schematics and relics are tiers 1 to 4 in the [table above](#loot-tiers). A reward you left
unclaimed because your inventory was full is handed to you after the site closes.

## Getting the items

You craft the Precursor Gate, the Expedition Keys and the Relic Bench. Everything else is found:

| Item | Where it comes from |
| --- | --- |
| Survey Hull, Rusted Survey Hull, Latticework, Lattice Floor, Resonance Crystal Block, Glyph Stone, Arc Grate | Ruin walls and rooms. They are hard but mineable and drop themselves |
| Log Terminal | Found in ruins only. A mined terminal drops Survey Hull, so read it first |
| Data Shards | Log rooms in bunkers and crash sites, and the caches in sealed sites |
| Precursor Gate Frame and Core | Crafted; a [ruined gate](Lattice-Temple.md#the-ruined-gate) stands at every new Lattice Citadel |
| Expedition Keys | Crafted, or won by clearing a [sealed site](Sealed-Sites.md) |
| Relic Bench | [Crafted](Relic-Bench.md#make-the-bench) |
| Rolled relics | Won by clearing a sealed site |
| Expedition Map | Supply loot, or a quest reward |
| Ruin Scanner | Component loot, or a quest reward |
| Keycards | Keycard rooms and better loot |
| Relics | Vaults: some always hold a specific relic, and any tier-4 roll may add one |
| Precursor relics, Starlogs | The vaults of the [Precursor Trail](Precursor-Trail.md) |
| Starlog Shards | Tier 2 and 3 loot on the trail's worlds; rarely, bunker salvage and crash-site wrecks; four rebuild a Starlog at a Log Terminal |
| Vault Caches, puzzle blocks, Ruin Spawners, Atmosphere Cores, reinforced walls | Part of the ruin. They cannot be broken in survival and never drop |
| Sentinel and Warden Sentinel spawn eggs | Creative only |

Relics, Starlogs, Starlog Shards, data shards and keycards can never be crafted, and NeroEconomy will not trade
them.

[Home](Home.md)
