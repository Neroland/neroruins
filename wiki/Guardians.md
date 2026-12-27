# Guardians

In a ruin, a guardian zone comes before every puzzle gate. You cannot reach the gate without passing through it.

## Sentinel

NeroRuins' mechanical guard, in three marks.

| Mark | Health | Melee | Charged shot | Armour |
| --- | --- | --- | --- | --- |
| Sentinel Mk I | 24 | 3 | 2 | 4 |
| Sentinel Mk II | 40 | 5 | 4 | 8 |
| Sentinel Mk III | 64 | 7 | 6 | 12 |

Up close it strikes with a claw. Between 4 and 16 blocks, with a clear line of sight, it stops, sparks for
one second and fires an arc that hits only its target. The shot never damages blocks or starts fires and
recharges after three seconds. Sentinels drop salvage, better for higher marks. Sentinels from a Ruin
Spawner never despawn; spawn eggs exist for all three marks.

## Warden Sentinel

The boss at the end of every [sealed site](Sealed-Sites.md). It wakes when somebody enters its room, shows a boss bar and
fights in three phases.

![The Warden Sentinel at the start of its second phase](https://raw.githubusercontent.com/Neroland/neroruins/main/art/sites/warden_60.png)

| | At tier 1, alone |
| --- | --- |
| Health | 200 |
| Melee | 9 |
| Armour | 8 |

Each tier above the first adds 20% health and 15% damage. Each extra player in the room when it wakes adds 25% health.

- **Phase 1:** it sweeps its blade at everyone close by, and fires three arc shots at players it can see.
- **Phase 2** (two thirds health): it also slams the ground, which throws you into the air, and calls Sentinels to help.
- **Phase 3** (one third health): it moves faster, and marks spots on the floor. Step off a marked spot before the arc
  strikes 1.5 seconds later.

Between phases it staggers for a moment and cannot be hurt. Only damage from players counts. If nobody fights it for five
seconds, it heals fully and starts again from phase 1. Its attacks never damage blocks.

It drops salvage, 1 or 2 Nero Alloy Plates and sometimes a component. The real prize is the
[relic, the cache and the way out](Sealed-Sites.md#the-warden-and-your-reward). A creative spawn egg exists.

## Ruin Spawner

- Wakes only for players in survival or adventure mode within 8 blocks. Creative and spectator players do
  not wake it. In a [sealed site](Sealed-Sites.md) it watches its whole room instead, and only that room.
- Spawns one guardian every five seconds while fewer than four hostile mobs are nearby, and nothing on
  Peaceful.
- Has a limited budget — 4, 6 or 8 guardians for tiers 1, 2 and 3 — then goes dark for good.
- Cannot be broken in survival.

## Arc Grate

A floor trap. When charged it shocks a survival player who steps on it for 3 damage, then goes dark for
three seconds. Mobs cross it unharmed. Arc Grates can be mined.

## Spawn tables

What a spawner summons comes from data files in `data/<namespace>/spawn_tables/`, one per family, which
data packs can change. Each entry is an entity id with a weight and a tier range. Entries for other mods —
for example NeroCreatures' Rogue Androids, Rogue Drones, Void Crawlers, Lunar Stalkers and Crystal Golems —
are optional: when the mod is not installed they are skipped. Zombies and skeletons are the fallback.

[Home](Home.md)
