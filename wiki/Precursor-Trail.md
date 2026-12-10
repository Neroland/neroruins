# The Precursor Trail

The Halcyon crew were not the first to cross these worlds. Under the Ark's own signal they found an older
one, left by makers they called the **Precursors**, and followed it world by world. The Precursor Trail is
that journey: seven **Starlogs**, one in the headline ruin of each stop, each pointing to the next.

The trail needs **Nerospace** (its worlds are the stops). Without Nerospace nothing on this page generates,
and the items still load but do nothing special.

## The stops

| Order | World | Ruin that holds the Starlog | Vault |
| --- | --- | --- | --- |
| 1 | Luna | the Halcyon Ark's severed section | the captain's vault |
| 2 | Mars | the **rover wreck** (new) | the rover's cargo vault |
| 3 | Cindara | the *Meridian* | the keystone vault |
| 4 | Nyxara | the Lattice Citadel | the sanctum vault |
| 5 | Europa | the Colony Field citadel | the reliquary |
| 6 | Titan | the Survey Lab complex | the lab vault |
| 7 | Pluto | the **Origin Vault** (new) | the Origin Vault |

A Starlog is part of that vault's claim, so it is rolled, held and delivered like the rest of your rewards
(see [Vaults and loot](Vaults-and-Loot.md)). Only that ruin's vault in that world holds it: the same ruin on
another world, or a copy built by the gallery, does not.

### The rover wreck (Mars)

A Precursor-era survey rover that rolled in the canyon wind, now half buried on Mars' canyons, dunes and
polar caps (and their terraformed forms). It counts as a Crash Site outpost for your Expedition Record. Its
cargo vault is sealed by a Ballast Plate puzzle; a cabin locker holds salvage and a Log Terminal stands by
the hatch.

### The Origin Vault (Pluto)

The end of the trail replaces the Lattice Temple complex on Pluto. It is a Lattice Temple citadel: a sealed
hall with a Ballast Plate puzzle and two guardian spawners that wake Lattice Temple Sentinels. Its vault
always holds the **Origin Lodestar**, a relic found nowhere else, and claiming it completes the trail.

## Decoding a Starlog

Use a Starlog on any **Log Terminal**:

1. The terminal plays that world's crew log, a short entry from the Halcyon crew who followed the trail.
2. Your personal milestone `neroruins:trail/<world>` opens.
3. The next stop's headline ruin is **charted** into your own Expedition Record.

The Starlog is kept: decode it again to reread the log or to chart the next ruin from somewhere else.

The chart is the nearest already generated headline ruin of the next world, measured from where you stand
(the same coordinates on the next world). If that world has none generated yet, the terminal charts the most
likely site instead and says so: nothing is built there until someone travels close, so the site can still
move. A chart is forgotten as soon as you enter the ruin it marks.

Charts are written only to your own record and only when the server records ruin positions
(`privacy.recordDiscoveryPositions`). With that setting off the log still plays and the milestone still
opens, but nothing is charted. You can hold up to 16 charts.

Decoding the Pluto Starlog plays the final log. Claiming the Origin Vault opens `neroruins:trail/complete`.

## Starlog Shards

Lost a Starlog, or someone else claimed it first? **Starlog Shards** drop now and then from tier 2 and 3
loot on the trail's worlds and, rarely, from Survey Bunker salvage and Crash Site wrecks anywhere. Four shards used together on
a Log Terminal rebuild the Starlog of the **earliest** stop you have not decoded yet. Once every Starlog is
decoded, shards have nothing left to rebuild.

## The Atmosphere Core

The ruins that hold a Starlog have an **Atmosphere Core** standing near their vault (and so do the same
ruins where they generate on other worlds). A working core keeps a bubble of breathable air over the ruin on an airless world, through
Nerospace's oxygen system.

- It wakes for good once that ruin's sealed vault has been opened, by anyone.
- Until then, it also runs on **energy**: pipe in Neroland Core energy (FE) and it spends
  `trail.atmosphereCoreEnergyPerTick` (default 20) per tick while it runs.
- The bubble's radius is `trail.atmosphereCoreRadius` (default 24 blocks). The air is refreshed every two
  seconds and runs out a few seconds after the core stops.
- Right-click a core to read its state and stored energy.
- Cores are part of the ruin and cannot be broken in survival. A core removed in creative takes its air with
  it at once.

Without Nerospace a core is decorative.

## Precursor relics

Three relics outside the nine story relics (tag `neroruins:precursor_relics`). Each trail vault from Luna to
Titan has a `trail.precursorRelicChance` (default 35%) of also holding its stop's relic; the Origin Vault
always holds the Lodestar.

| Relic | From | While held in either hand |
| --- | --- | --- |
| Precursor Rebreather | Luna, Europa, Titan | a small pocket of breathable air around you (radius `relics.rebreatherRadius`, 1 to 3, default 2), refreshed every second; it is gone the moment you put it away, die, leave or change world |
| Gravity Anchor | Mars, Cindara, Nyxara | knockback resistance (`relics.gravityAnchorKnockbackResistance`, default 0.5), and on a low-gravity Nerospace world gravity raised by `relics.gravityAnchorGravityBoost` (default 35%; Minecraft 1.20.5 and later) |
| Origin Lodestar | the Origin Vault | you fall gently |

Their effects stop the moment you stop holding them and are never saved on your character. Like every relic,
they cannot be crafted and NeroEconomy will not trade them.

## Host-world loot

On the trail's seven worlds, tier 2 and tier 3 loot rolls one extra item from that world: its own Nerospace
materials (tag `neroruins:loot/host_<world>`), a vanilla fallback, or now and then a Starlog Shard. Every Nerospace
item is optional: without Nerospace the fallback drops instead.

## On your map

With a Neroland map mod (for example NeroMaps) the trail shows on your own map only:

- each chart is a **Charted by a Starlog** marker on the Ruins layer;
- each stop you have charted or decoded gets a badge on its world in the map's world list.

See [Map layers](Map-Layers.md).

## Quests

With NeroQuests installed, the **Precursor Trail** chapter follows the seven decodes in order, then the
Origin Vault, plus a side quest for bringing back a Precursor relic. See
[Expedition Notes](Expedition-Notes.md).

## Milestones

| Gate | Opens when |
| --- | --- |
| `neroruins:trail/luna`, `/mars`, `/cindara`, `/nyxara`, `/europa`, `/titan`, `/pluto` | you decode that world's Starlog |
| `neroruins:trail/complete` | you claim the Origin Vault on Pluto |

They are records: nothing in NeroRuins checks them to let you in or keep you out.

## Turning it off

`trail.enabled=false` stops trail vaults adding Starlogs and relics and stops terminals decoding Starlogs and
shards. The rover wreck and Origin Vault still generate (as Crash Site and Lattice Temple ruins); turn them
off with their families' `worldgen.*` switches. See [Configuration](Configuration.md).

[Home](Home.md)
