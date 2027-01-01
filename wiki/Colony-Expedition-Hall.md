# Colony Expedition Hall

The **Expedition Hall** is a building for [NeroColonies](https://www.curseforge.com/minecraft/mc-mods/nerocolonies). Its
Scouts pack a lantern and some food, go out to look for relics and bring home what they find. It needs NeroColonies 1.15.0
or later. Without NeroColonies nothing changes: the building is only data, and NeroRuins gets no new block or item from it.

![The three levels of the Expedition Hall](https://raw.githubusercontent.com/Neroland/neroruins/main/art/colony/neroruins_expedition_hall.png)

## The building

| Level | Size (W x D x H) | Colony stage | What is new |
| --- | --- | --- | --- |
| Expedition Hall I | 11 x 9 x 11 | Settled | A steep lodge with a [Relic Bench](Relic-Bench.md), a planning table and two finds on show |
| Expedition Hall II | 15 x 13 x 15 | Growing | A signal tower, and glyph columns in the yard |
| Expedition Hall III | 21 x 17 x 19 | Thriving | A higher tower, a round relic hall under a glass dome and a glyph arch over the path |

![Inside the Expedition Hall](https://raw.githubusercontent.com/Neroland/neroruins/main/art/colony/neroruins_expedition_hall_inside.png)

The colony builds it when everything on the bill is in storage. Most of it is **Survey Hull**, **Latticework** and **Lattice
Floor**. There is no recipe for those: mine them in the ruins you explore. The hull and lattice behind a puzzle are
reinforced and cannot be mined, but the rest of a ruin is yours to take. The other blocks are metal and glass from
Neroland Core. A colony can have one Expedition Hall.

## Relic trips

Two Nerans set off by themselves when storage holds enough food and a lantern, at most once a day. The owner and Chiefs can
send a bigger party with `/nerocolonies jobs expedition <nerans>`. Everybody comes home after a day. Each Neran of the
party brings:

| Chance | What |
| --- | --- |
| always, 1 or 2 finds | Survey Hull, Rusted Survey Hull, Latticework, Lattice Floor, Glyph Stones, Resonance Crystal Blocks, amethyst, Nero Alloy Plates or Starsteel |
| 35% | A data shard from a bunker, a crash site or a sealed site, a Ruin Scanner, or a Void Crystal |
| 6% | An Expedition Key I, or one of three relics: the Surveyor's Compass, the Pale Survey Lens or the Field Recorder |

So a hall also brings home much of what its own next level needs. A trip finds no vault and opens none: your own vault
rolls, your archive and your Expedition Record do not change until you read or claim something yourself.

## Good to know

- The Relic Bench in the hall is an ordinary one. Anybody who may use blocks in the colony can use it.
- The finds on show are plain blocks. They have no loot in them.
- NeroRuins stores nothing for the building and nothing about who sent a party.

## For pack makers

The files are in `data/neroruins/nerocolonies/blueprints/` and `data/neroruins/nerocolonies/duties/expedition_hall.json`. The
finds are the loot table `neroruins:expedition/relic_trip`, rolled once for each Neran of the party. A data pack can
replace any of them.
