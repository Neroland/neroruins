# NeroRuins

> Part of the Neroland sci-fi Minecraft mod ecosystem, built on **Neroland Core**.

**Status:** beta — version `0.18.0`. Six ruin families with puzzles, guardians, per-player vaults,
relics, data logs and expedition tools, and sealed sites to run again and again. Requires **Neroland Core 1.42.0**; most ruins generate on
**Nerospace**'s worlds. Player documentation lives in the [wiki](wiki/Home.md).

The Minecraft 1.20.3 and 1.20.5 builds use NeoForge 20.3.8-beta and 20.5.21-beta, respectively.

## Features

- Six ruin families — Survey Bunker, Lattice Temple, Halcyon Ark, Survey Lab, Colony Field and Crash Site —
  in outpost, complex and citadel sizes, each a jigsaw hub with seeded satellite structures
  (`worldgen.structure.ComplexHub`, `worldgen.placement.SatellitePlacement`). Structure pieces are authored
  as JSON specs in `tools/templates/` and built into NBT by `tools/build_templates.py`.
- An Expedition Hall for NeroColonies (data only; `tools/gen_colony_blueprints.py`): Nerans go on relic trips.
- Six puzzle types seeded per instance by the `neroruins:puzzle_seed` processor (`puzzle/`), Sealed Doors,
  and reinforced unbreakable shells around gated rooms.
- Guardians: the Sentinel entity, the Ruin Spawner with data-driven `spawn_tables/`, and the Arc Grate
  (`guardian/`).
- Vault caches with per-player rolls and held rewards (`vault/`, `data/ClaimLedger`), tiered loot with
  optional sibling-mod entries (`neroruins:mod_loaded`) and nine relics (`neroruins:relic_chance`).
- The data-log archive and Codex, the Expedition Record, Expedition Map and Ruin Scanner.
- The Precursor Trail (`trail/`, with Nerospace): seven Starlogs across the Nerospace worlds, decoded at Log
  Terminals to chart the next stop; Starlog Shards; the Atmosphere Core (Nerospace oxygen through the optional
  `compat/NerospaceCompat` bridge, Core energy); three Precursor relics; the Mars rover wreck and Pluto Origin
  Vault (`tools/precursor_trail_layout.py`). See [the wiki page](wiki/Precursor-Trail.md).
- Sealed sites (`run/`, `gate/`): a Precursor Gate opened with one of five Expedition Keys leads a party into a site built
  from the key's seed and tier, with guard, puzzle and side rooms, twists and the Warden Sentinel (`guardian/`). Rooms are
  authored in `tools/sealed_site_layout.py`. See [the wiki page](wiki/Sealed-Sites.md).
- Rolled relics with random bonuses, and the Relic Bench that rerolls them (`relic/`,
  [wiki page](wiki/Relic-Bench.md)).
- `/neroruins return` brings any player out of a sealed site.
- Operator commands `/neroruins gallery [family]` and `/neroruins bench <structure> [samples]`.
- A read-only NeroLink link module (`link/`, [USING-NEROLINK.md](USING-NEROLINK.md)): the requester's own
  archive, expeditions, vault counts, sealed site progress and milestones, with no coordinates.

## Build targets

- **Minecraft:** 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8 (also 1.21.7), 1.21.10 (also 1.21.9), 1.21.11, 26.1, 26.1.1,
  26.1.2, 26.2, 26.3, 26.4 and 26.4.1
- **Minecraft 1.20 builds:** 1.20 through 1.20.6 on Fabric,
  1.20 through 1.20.4 and 1.20.6 on Forge, and 1.20.2 through 1.20.6 on NeoForge
- **Loaders:** NeoForge, MinecraftForge/Forge, Fabric (60 build targets)
- **Java:** 17 for 1.20 through 1.20.4, 21 for 1.20.5 through 1.21.x,
  and 25 for 26.x
- Mod id: `neroruins` · package `za.co.neroland.neroruins`

## Layout

The build is the repo root, with a flattened cross-loader structure driven by Stonecutter:

- `common/` — shared, loader-agnostic source spliced into every loader node
- `fabric/` — Fabric Loom
- `forge/` — ForgeGradle
- `neoforge/` — ModDevGradle
- `stonecutter.gradle.kts` — the real root build script (there is no root `build.gradle.kts`)

## Building

```sh
./gradlew :fabric:26.3:build          # current target
./gradlew :neoforge:26.1.2:build :neoforge:26.2:build :neoforge:26.3:build \
          :forge:26.1.2:build :forge:26.2:build :forge:26.3:build \
          :fabric:26.1.2:build :fabric:26.2:build :fabric:26.3:build   # the nine 26.x cells
```

The 1.21.x cells build the same way, e.g. `./gradlew :neoforge:1.21.1:build`.

## Progression & quests

NeroRuins reports explorer progress through **Neroland Core**: player-scope record gates
(`neroruins:first_log`, `first_vault`, `puzzle_solver`, `codex/<chapter>`, `first_site_cleared`, `site_tier_3`, `site_tier_5`), the world threshold channel
`neroruins:vault_claimed` (scope = ruin type, rungs 1 / 10 / 50 — never a player or position) and the item
tags `neroruins:relics`, `neroruins:rolled_relics` and `neroruins:keycards`. It also ships three **NeroQuests**
chapters (Expedition Notes, The Precursor Trail and Sealed Sites) that appear when NeroQuests is installed and are inert
otherwise (NeroQuests is optional). Details: [wiki/Expedition-Notes.md](wiki/Expedition-Notes.md).

## Privacy & telemetry

> **Telemetry notice:** NeroRuins sends anonymous error reports (stack trace + mod/game
> versions only — never IPs, usernames, UUIDs, or world data) to the developers via Sentry
> (EU servers) so crashes can be fixed. On by default — opt out any time by setting `telemetryEnabled = false`
> in `config/neroruins.properties`. Full details:
> [PRIVACY.md](https://github.com/Neroland/neroruins/blob/main/PRIVACY.md).

See [`AGENTS.md`](AGENTS.md) / [`CLAUDE.md`](CLAUDE.md) for agent and contributor context.
