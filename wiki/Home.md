# NeroRuins Wiki

**NeroRuins** fills the Neroland worlds with ruins: abandoned Survey bunkers, labs and colonies, a broken
generation ship, crashed freighters and the temples of the vanished Architects. Each ruin has rooms to
explore, guardians, a puzzle gate, a vault and data logs that tell one story across nine chapters.

The Minecraft 1.20 series is supported on Fabric from 1.20 through 1.20.6, Forge from 1.20
through 1.20.4 and on 1.20.6, and NeoForge on 1.20.2 through 1.20.6. Later builds cover 1.21.1, 1.21.3, 1.21.4,
1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1 on all three loaders.

> **Version 0.18.0, beta.** New in this version: the [Expedition Hall](Colony-Expedition-Hall.md) for NeroColonies, and
> ruins count towards NeroTrophies' Trophy Seasons. New since
> 0.16.0: [Sealed Sites](Sealed-Sites.md), expeditions you can run again and again.
> If anything breaks, please [report it](https://github.com/Neroland/neroruins/issues).

The Minecraft 1.20.3 and 1.20.5 builds use NeoForge 20.3.8-beta and 20.5.21-beta, respectively.

## Requirements

- **Minecraft** 1.20 releases listed above, plus 1.21.1–1.21.11, 26.1.2, 26.2,
  26.3, 26.4 or 26.4.1 on NeoForge, Forge or Fabric.
- **Neroland Core 1.42.0 or later** (below 2.0), on the same loader and
  Minecraft release.
- **Nerospace** (optional, but needed for most ruins): every Nerospace world has a headline ruin, and the
  Halcyon Ark generates in its station dimension; see [Ruins by world](Worlds.md). Without Nerospace only
  the Earth bunker generates (and the Ark in vanilla void worlds).
- Other Neroland mods are optional. When installed, their items join the loot and NeroCreatures mobs join
  the guardian lists. NeroQuests adds [three quest chapters](Expedition-Notes.md).

## Ruins

| Family | Where | Page |
| --- | --- | --- |
| Survey Bunker | rare on Earth's dry land; moons and planets | [Survey Bunker](Survey-Bunker.md) |
| Lattice Temple | citadel on Nyxara; the Origin Vault on Pluto; complexes on Nyxara, Cindara, Venus, Saturn, Neptune and Ganymede; wayshrines on moons and planets | [Lattice Temple](Lattice-Temple.md) |
| Halcyon Ark | the station's void; a severed section on Luna | [Halcyon Ark](Halcyon-Ark.md) |
| Survey Lab | citadel under Mars; labs on Greenxertz, Glacira, Mercury, Jupiter, Uranus, Titan and Callisto; outposts on moons and planets | [Survey Lab](Survey-Lab.md) |
| Colony Field | citadels on Glacira and Europa; complex on Greenxertz; outposts on moons and planets | [Colony Field](Colony-Field.md) |
| Crash Site | the *Meridian* on Cindara; the rover wreck on Mars; wrecks on moons and planets | [Crash Site](Crash-Site.md) |

Ruins come in up to three sizes: **outposts** (small, common), **complexes** and **citadels** (the
headline ruin of a world, deliberately rare). Each ruin is a hub with outlying satellite pieces; the
layout, room choices and satellites vary between worlds but are fixed for a given seed. [Ruins by
world](Worlds.md) lists what generates on each Nerospace world and how each world changes a ruin's look.

## Systems

- [Ruins by world](Worlds.md) — each world's ruins, host palettes and the palette file format.
- [Sealed Sites](Sealed-Sites.md): build a Precursor Gate, craft a key and run a new site every time, with a boss at the
  end.
- [Relic Bench](Relic-Bench.md): relics with random bonuses, and how to change them.
- [The Precursor Trail](Precursor-Trail.md) — seven Starlogs across the Nerospace worlds, the Atmosphere Core
  and the Precursor relics (needs Nerospace).
- [Demo World](Demo-World.md) — walk through a ready-built spire, two puzzle rooms with vaults, the Sentinels and
  a Precursor Gate.
- [Colony Expedition Hall](Colony-Expedition-Hall.md): a building for NeroColonies whose Nerans look for relics.
- [Puzzles](Puzzles.md) — the six puzzle types, Sealed Doors and vault modes.
- [Guardians](Guardians.md) — Sentinels, the Warden Sentinel, Ruin Spawners and Arc Grates.
- [Vaults and loot](Vaults-and-Loot.md) — per-player vault rolls, loot tiers, the nine relics and chart fragments.
- [Expedition tools](Expedition-Tools.md) — the Expedition Map, Ruin Scanner and Surveyor's Compass.
- [Map layers](Map-Layers.md) — your ruins, their rooms floor by floor and the compass bearing on a Neroland map.
- [Data shards and the archive](Data-Shards.md) — logs, terminals and the Codex.
- [Expedition Notes](Expedition-Notes.md) — progression milestones and the quest chapter.
- [Create compatibility](Create-Compatibility.md) — the ruin blocks a Create contraption leaves in place;
  loads only when Create is installed.
- [NeroLink](NeroLink.md) — your own NeroRuins progress in the NeroLink companion app.
- [Commands](Commands.md) · [Configuration](Configuration.md) · [Privacy](Privacy.md)

## Not yet included

Per-world decay for most families, NeroAgriculture planters in colony farms, named cemetery markers, an
Ark cryopod block, uses for the Reach Thermal Core and Rootglass Vessel beyond their held effects, an admin
placement command and companion-app pages.

## Error reporting

NeroRuins sends anonymous, mod-specific error reports to its Sentry project in the EU by default. Set
`telemetryEnabled=false` in `config/neroruins.properties` and restart to opt out. See [Privacy](Privacy.md).
