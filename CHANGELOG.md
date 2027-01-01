# Changelog

All notable changes to **NeroRuins** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.19.0] - 2027-01-01

### Added

- The **Expedition Hall** for NeroColonies 1.15.0 and later: a building in three levels, made of Survey Hull, latticework
  and Glyph Stones. Its Scouts go on relic trips and bring home ruin blocks, data shards and now and then a relic.

### Changed

- Built against NeoForge 26.4.1.9-beta on Minecraft 26.4.1.

## [0.18.0] - 2027-01-01

### Added

- Sealed sites, vaults, puzzles and newly found ruins count towards NeroTrophies' Trophy Seasons: four season challenges
  and two fastest times (any sealed site, and one of tier 3 or higher).

### Changed

- Requires Neroland Core 1.42.0.

### Fixed

- Errors that only follow from another mod's failed start are no longer sent as crash reports.
- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [0.17.0] - 2026-12-28

### Changed

- Block textures have new, slightly brighter shading: the Survey hull, latticework, doors, vault
  caches, conduits, the Precursor Gate, the Relic Bench and more. Every block keeps its own colours. Glyph Stones, the
  Resonance Crystal Block and the gate's glowing veil are unchanged.
- Requires Neroland Core 1.39.2.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check`).

## [0.16.1] - 2026-12-27

### Fixed

- On Forge for Minecraft 1.21.8 and 1.21.10, a newly generated chunk with a vault or a ruin spawner could fail to save when
  another mod adds data to blocks. The fix is in Neroland Core 1.39.1, which this version requires.

### Changed

- Requires Neroland Core 1.39.1.
- Updated Nerospace (optional) to 2.24.0.
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [0.16.0] - 2026-12-27

### Added

- Sealed sites: expeditions you can run again and again. Build a Precursor Gate (a ring of 15 frames and a core), use an
  Expedition Key on it and walk in with up to four players. Every site is a new set of guard rooms, puzzle rooms and
  optional side rooms in its own world, with a boss, a way home and 60 minutes on the clock.
- Five Expedition Keys, one for each tier, crafted from data shards and Neroland Core materials. A win may give a key one
  tier higher.
- Four twists: Low gravity, Darkness, More Sentinels and Timed vault. One at tiers 1 and 2, two from tier 3.
- The Warden Sentinel, a boss with three phases that scales with the tier and the size of the party.
- Three rolled relics (Lattice Sigil, Resonant Idol and Warden's Splinter) with random bonuses, and the Relic Bench, which
  rerolls one bonus for a data shard.
- A ruined gate on the plaza of every new Lattice Citadel, short of two or three frames.
- `/neroruins return` brings you out of a sealed site.
- Items you drop when you die in a site stay there while it is open, and come back to you when it closes.
- Server settings `runs.*` for sealed sites, and `relics.rolledEnabled`.
- A Sealed Sites quest chapter for NeroQuests, three trophies for NeroTrophies and three progression milestones.
- The NeroLink app data shows your sealed site progress (schema 2), without any coordinates.
- `/neroruins privacy export` and Neroland Core's export and erasure cover the new sealed site record.
- A Precursor Gate and a Warden Sentinel in the demo world exhibit and the gallery, which also shows the keys, the rolled
  relics and the Relic Bench.

### Changed

- Requires Neroland Core 1.38.1.
- `privacy.expeditionRetentionDays` also covers the sealed site record.
- Updated Nerospace (optional) to 2.23.1, NeoForge for 26.4.1 to 26.4.1.7-beta and NeoForm for 26.1.2 to 26.1.2-2.
- Updated the Neroland build plugins to 0.6.3.
- The build fetches Stonecutter from the Gradle plugin portal, so an outage of its own download server no longer stops a
  release.

### Fixed

- An open Sealed Door no longer blocks the way: players can walk through it instead of having to crouch.
- Crashes caused by another mod's broken mixin are no longer reported as NeroRuins crashes.

## [0.15.0] - 2026-12-24

### Added

- A NeroRuins exhibit in Neroland Core's demo world (Singleplayer, Nero Mods Demo) on Minecraft 26.3 and newer: a
  Lattice Temple spire with a running Atmosphere Core, the three Sentinels behind glass, Log Terminals under the nine
  relics, and two puzzle rooms with vaults you can solve on the spot, each with a short sign. The vaults in it pay out
  to every visitor and keep no record of who opened them.

### Changed

- Requires Neroland Core 1.37.3.
- Updated the Neroland build plugins to 0.6.1.
- Updated NeoForge, Forge and Fabric API to their latest builds.
- Crash reports name two tags differently (mc_side and build), because Sentry reserves the old names.
- Rewritten store page description: shorter, current, with a first-hour guide.

### Fixed

- The creative inventory no longer crashes when a Forge client joins a server without NeroRuins.

## [0.14.1] - 2026-12-20

### Fixed

- The Minecraft 26.4 builds compile again.

## [0.14.0] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta and Forge for 26.4 to 26.4-67.0.8.
- Updated the Neroland build plugins to 0.6.0.

## [0.13.4] - 2026-12-17

### Changed

- Exotic and Pluto loot tables name Neroland Core's Void Crystal Shard, which replaces Nerospace's Void Shard.
- Builds against Neroland Core 1.36.0. Neroland Core 1.36.0 or newer is now required.

## [0.13.3] - 2026-12-17

### Added

- Gallery images in `art/gallery/`, taken by the new `captureGallery` Gradle task (a Fabric 26.4 client game test that
  builds the gallery scene and saves 1920x1080 screenshots; see `art/gallery/README.md`).

### Changed

- Builds against Neroland Core 1.35.2, Nerospace 2.19.3. Neroland Core 1.35.2 or newer is now required.

## [0.13.2] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: NeoForge 26.4.0.31-beta, Forge 26.2-65.1.8, Fabric API 0.155.5+26.1.2, Fabric API 0.161.2+26.2, Fabric
  API 0.169.4+26.3, Fabric API 0.169.4+26.4, Neroland Core 1.35.1, Nerospace 2.19.0, Sentry 8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [0.13.1] - 2026-12-11

### Fixed

- Fabric 26.4: the game crashed while creating or loading a world, because the `/neroruins gallery` and
  `/neroruins bench` commands used a check that Minecraft 26.4 no longer accepts. Both now ask only for the operator
  permission; the gallery checks that it is run by a player in creative mode when it runs, as before.

### Changed

- Dependencies: Neroland Core 1.34.0, Forge 26.4-67.0.4, NeoForge 26.4.0.21-beta and Nerospace 2.16.0 (optional).

## [0.13.0] - 2026-12-11

### Changed

- Display names: the Survey Scanner is now the **Ruin Scanner**, and the puzzle pieces Conduit, Conduit Source and
  Conduit Lock are now the **Precursor Conduit**, **Precursor Conduit Source** and **Precursor Conduit Lock**, so
  they no longer share a name with vanilla's Conduit or other Neroland items. Only the English names change: the
  ids `neroruins:survey_scanner`, `neroruins:conduit`, `neroruins:conduit_source` and `neroruins:conduit_lock`, their
  recipes, loot and tags stay the same, so existing worlds keep their items and puzzles.
- Loot: the machine-components vault tier (`#neroruins:loot/components_machine`) now rolls Neroland Core's Speed,
  Efficiency and Capacity Modules, which moved into Core in 1.33.0. The old NeroTech and NeroColonies module
  entries are gone.
- Requires Neroland Core 1.33.0 (was 1.32.0).
- Dependencies: Neroland Core 1.33.0, Nerospace 2.15.2, NeoForge 26.4.0.16-beta, Forge 26.4-67.0.2.
- Build: the main development target is now Minecraft 26.4 (settings plugin 0.4.0); older lines are backports.

## [0.12.2] - 2026-12-10

### Fixed

- Minecraft 26.4: creating or loading a world no longer stops on "Preparing for world creation". Minecraft 26.4
  accepts only its own command argument types, and this mod's commands used Brigadier's text and number arguments,
  which crashed the command setup. They now use Neroland Core's `CommandArguments`, which picks the right type for
  each Minecraft version; the commands work as before.
  Tab completion goes through `CommandArguments.suggest` too, since 26.4 also rejects Brigadier's own suggestion
  providers.

### Changed

- Dependencies: Neroland Core 1.32.0, NeroSpace 2.14.0.
- Store page: the NeroLink app is out of beta, so the description now links to the app instead of the beta sign-up.

## [0.12.1] - 2026-12-10

### Fixed

- Crash reporting could crash the game: when another mod logged an error whose exception chain loops back on itself,
  the log listener followed the loop until the stack overflowed and the log call threw. It now walks each chain once,
  stops after 64 exceptions, and never lets its own failure reach the code that was logging.

### Changed

- Dependencies: Neroland Core 1.31.1.

## [0.12.0] - 2026-12-10

### Added

- **The Precursor Trail**, a journey across Nerospace's solar system. Each world's headline ruin holds a Starlog;
  decode it at a log terminal to hear the Halcyon crew's log and chart the next world's headline ruin on your map.
  The trail runs Luna, Mars, Cindara, Nyxara, Europa, Titan and ends at the Precursor Origin Vault on Pluto. Every
  step is a record gate (`neroruins:trail/<world>`, `neroruins:trail/complete`) and nothing is locked behind it.
- **Starlog Shards** in salvage caches (and Nerospace's Ancient Ruins): four assemble into the next Starlog you need.
- **Rover wreck** on Mars, a distress-signal wreck holding the Mars Starlog, and the **Precursor Origin Vault** on
  Pluto with its guardian.
- **Atmosphere Core**: headline ruins on airless worlds carry one. Solve the ruin's puzzle or feed it Neroland energy
  and it fills the ruin with breathable air through Nerospace's oxygen API.
- **Precursor relics**: the Precursor Rebreather (a small personal air bubble), the Gravity Anchor and the Origin
  Lodestar.
- **Host-world looks**: ruins take on the stone, ice or regolith of the world they stand on (datapack palettes under
  `data/<ns>/neroruins/host_palettes/`).
- **Ruins on every Nerospace world**: Mercury, Venus, Jupiter, Saturn, Uranus, Neptune, Pluto, Europa, Titan, Ganymede
  and Callisto now have a headline ruin; see the new Worlds wiki page.
- Vault loot on trail worlds includes that world's own materials.
- A Precursor Trail chapter in the NeroQuests pack, and `/neroruins gallery` shows the new blocks, items and sites.

### Changed

- Nerospace is an optional compile-time integration through its public API (2.13.0 or later); no reflection.
- Neroland Core 1.31.0.

## [0.11.0] - 2026-12-08

### Added

- Minecraft 26.4 on NeoForge, Fabric and Forge.
- The code is updated for the Minecraft 26.4 API (block sound sets, menu slot sections, the new screen, command permission and client registry calls).

### Changed

- Dependencies: Forge 26.4-67.0.0, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4, Neroland Core 1.31.0, Forge 26.2-65.1.7, Forge 26.3-66.1.11, JEI 29.54.0.123 (26.1.2), JEI 31.25.0.136
  (26.3), the Neroland convention plugins 0.3.0.

## [0.10.0] - 2026-12-05

### Added

- **Ruin rooms on the map.** A new map layer, `neroruins:rooms` (Neroland Core 1.27.0 map API): for each ruin in the
  viewer's own Expedition Record that still holds its position, one area per room (structure piece) with the room's
  height band, so a map such as NeroMaps 1.0.0 can show the ruin floor by floor. Room shapes come from structure data
  the server already holds for loaded chunks and are remembered in memory until the server stops; nothing is loaded
  or generated for the map, nothing new is stored, and nobody else's expeditions are used.
- **Chart fragments in vaults (with NeroMaps).** When NeroMaps is installed, a vault claim may also hold one
  `neromaps:chart_fragment` (`loot.chartFragmentChance`, default 0.25, 0 turns it off). Three fragments make a chart
  to another NeroRuins complex this world has already generated, of the same size or one size up, marked
  "Charted ruin". The same vault always gives the same piece. Fragments name no player, and NeroRuins still does not
  depend on NeroMaps.
- **Create compatibility (optional, data only).** The Vault Cache, every puzzle fixture (Sealed Door, Glyph Lock,
  Glyph Clue, Conduit, Conduit Source, Conduit Lock, Resonance Pylon, Tuning Crystal, Card Reader, Relic Socket,
  Ballast Plate), the Ruin Spawner and the four reinforced shell blocks are tagged `create:non_movable`, so a
  contraption cannot carry a vault out to claim it again or lift a puzzle out of its room. The tag loads only when
  Create is installed (Forge 1.20.1, Fabric 1.20.1, NeoForge 1.21.1); NeroRuins does not depend on Create. New
  wiki page `Create-Compatibility.md`.

### Changed

- Neroland Core 1.27.0 is the compiled version (its map API carries the rooms' height bands).
- Loader patch updates: NeoForge 21.1.268 (1.21.1), 26.1.2.130, 26.2.0.95 and 26.3.0.119; Forge 66.1.9 (26.3); Fabric API 0.92.13 (1.20.1), 0.116.19 (1.21.1), 0.141.7 (1.21.11), 0.155.4 (26.1.2),
  0.161.1 (26.2) and 0.169.0 (26.3).

## [0.9.1] - 2026-12-03

### Changed

- Build: the Gradle scripts use neroland-gradle 0.2.0. Maven Central dependencies are fetched through Google's
  mirror first, so release builds stall less often when Maven Central is slow (`-Pneroland.centralMirror=false`
  turns the mirror off).
- The GitHub wiki copy of each page now opens with a link to the same page on nerolandmc.net (wiki publish workflow only; the mod is unchanged).

## [0.9.0]

### Added

- A NeroLink link module (`neroruins`, schema 1). With the NeroLink bridge installed, the companion app can show a
  player their own data-log archive and Codex progress, the ruins they have entered, how many vaults they have
  claimed and how many held rewards wait for them (per world), and which NeroRuins milestones they have reached,
  plus a catalogue of ruin families, sizes, loot tiers and Codex chapters. It is read-only, sends no coordinates
  and nothing about other players, and stores nothing new. See the wiki's NeroLink page and `USING-NEROLINK.md`.

## [0.8.3] - 2026-12-02

### Changed

- Build: the Gradle scripts now use the shared Neroland convention plugins (`za.co.neroland.*` from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle)), so they hold only what NeroRuins does differently.

### Fixed

- The 26.x jars now declare an upper Minecraft bound (for example `[26.3,26.4)` on NeoForge, `>=26.3 <26.4` on
  Fabric), so they no longer claim to load on newer Minecraft versions they were never built for.
- Forge: `mods.toml` now declares the minimum Forge build NeroRuins was compiled against, and the bundled Sentry
  matches the version the other loaders ship (8.64.0).

## [0.8.2]

### Changed

- Build: every Gradle script is now Kotlin DSL (`settings.gradle.kts`, `stonecutter.gradle.kts` and each
  loader's `build.gradle.kts`). The conversion is one to one: the jars, their contents and the build
  tasks are unchanged. The inert root `build.gradle` is now an inert `build.gradle.kts`, kept so Dependabot still finds the Gradle project.

## [0.8.1] - 2026-11-28

### Changed

- Oxygen-supply caches in ruins now hold Nerospace's Pathfinder Suit helmet and boots in place of the
  old oxygen-suit pieces, at the same odds as before. The radiation lining can still turn up. With a
  Nerospace older than 2.7.0 these caches give no suit pieces, and none of these appear when Nerospace
  is not installed.

## [0.8.0] - 2026-11-27

### Added

- Builds for Minecraft 1.21.3, 26.1 and 26.1.1 on Fabric, Forge and NeoForge, matching Neroland Core's cells.

### Changed

- The salvage-metal and supplies-food loot tags name the Neroland Core items (`nerolandcore:`), since
  every Nero ore and its raw material moved to Core 1.25.0.
- Requires Neroland Core 1.25.0 or newer.

## [0.7.2]

### Added

- Minecraft 1.20.2, 1.20.3 and 1.20.5 on NeoForge, with Neroland Core 1.24.0 or newer.

## [0.7.1] - 2026-11-25

- Java 17 builds for Minecraft 1.20 through 1.20.4 on Fabric and Forge,
  and 1.20.4 on NeoForge.

## [0.7.0] - 2026-11-24

### Added

- Minecraft 1.20.5 on Fabric and 1.20.6 on Fabric, Forge and NeoForge, with
  Neroland Core 1.23.0. The legacy jars package ruin templates, loot tables and
  tags in the directories those Minecraft versions read.

## [0.6.0] - 2026-11-22

### Added

- Your NeroRuins records (archive, vault claims, held rewards and Expedition Record) now appear in Neroland Core's
  `/neroland data exportme` (Core 1.20.1): the same document as `/neroruins privacy export`, without your UUID,
  for online and offline players, never written to disk.

### Changed

- Builds against Neroland Core 1.20.1 (was 1.19.0), so Core 1.20.1 or later is required.

### Fixed

- Error reports no longer go silent when another mod starts Sentry: NeroRuins now reports through its own
  isolated Sentry client instead of the shared global one. Same opt-out, filtering and scrubbing; no new data.
- Handled-exception reports now keep their `handled`/`source` tags (they were set in a way Sentry 8 drops).

## [0.5.3] - 2026-11-26

### Added

- A `neroruins:expedition_target` map layer: while you hold a Surveyor's Compass, the map shows a bearing marker
  in the compass's direction. It is drawn at a fixed distance along the compass point, with the distance band as a
  detail, so it is never more precise than the compass's own reading. Only you see it, and only while you are
  online and holding the compass.
- Record gates `neroruins:discovered/<family>` (bunker, survey lab, crash site, colony field, lattice temple,
  Halcyon Ark), opened the first time you stand inside a ruin of that family. Players who explored earlier are
  credited the next time they enter one.
- The `neroruins:temple_cleared` record gate is now opened: when the last guardian of a Lattice Temple falls and
  every Ruin Spawner in it is spent, the player who landed the blow and every survival or adventure player inside
  the temple are credited. Nothing new is stored.

## [0.5.2] - 2026-11-21

### Changed

- Transitioning to stable versions: the alpha/beta label is dropped from the version number, so this release is **0.5.2** (previously 0.5.2-beta.1). Nothing else changes with the version label.

## [0.5.2-beta.1] - 2026-11-16

Your discovered ruins on a Neroland map. Requires **Neroland Core 1.19.0**.

### Added

- A `neroruins:ruins` map layer through Neroland Core's map API: the hubs of ruins you have entered, from your
  own Expedition Record, drawn in a claimed state where you claimed a vault. Only you see them; a ruin whose
  position was not kept or has expired is not shown. NeroRuins stores nothing new for it.

### Dependencies

- Updated Neroland Core from 1.17.4 to 1.19.0 (map API).
- Updated Fabric Loader from 0.19.5 to 0.20.1.
- Updated Fabric API (Minecraft 1.21.1) from 0.116.17+1.21.1 to 0.116.18+1.21.1.
- Updated Fabric API (Minecraft 26.3) from 0.162.0+26.3 to 0.166.2+26.3.
- Updated NeoForge (Minecraft 1.21.1) from 21.1.265 to 21.1.266.
- Updated NeoForge (Minecraft 26.1.2) from 26.1.2.116 to 26.1.2.126.
- Updated NeoForge (Minecraft 26.2) from 26.2.0.90 to 26.2.0.93.
- Updated NeoForge (Minecraft 26.3) from 26.3.0.76 to 26.3.0.103.
- Updated Forge (Minecraft 1.21.1) from 1.21.1-52.1.20 to 1.21.1-52.1.21.
- Updated Forge (Minecraft 1.21.11) from 1.21.11-61.2.4 to 1.21.11-61.2.5.
- Updated Forge (Minecraft 26.1.2) from 26.1.2-64.1.4 to 26.1.2-64.1.6.
- Updated Forge (Minecraft 26.2) from 26.2-65.1.4 to 26.2-65.1.6.
- Updated Forge (Minecraft 26.3) from 26.3-66.0.11 to 26.3-66.1.8.
- Updated JEI (Minecraft 26.1.2) from 29.47.0.109 to 29.53.0.115.
- Updated JEI (Minecraft 26.2) from 30.42.0.236 to 30.48.0.244.
- Updated JEI (Minecraft 26.3) from 31.12.0.65 to 31.17.0.113.
- Updated the EMI port for Minecraft 26.3 to build+62 on Fabric and NeoForge.
- Updated Stonecutter from 0.9.8 to 0.10.
- Updated the Gradle distribution from 9.8.1 to 9.9.1.
- Updated the Sentry Java SDK from 8.60.0 to 8.64.0.

## [0.5.1-beta.1] - 2026-11-09

Log Terminals no longer drop as empty terminals, plus a guard that keeps loot-only items uncraftable. Requires
**Neroland Core 1.17.4**.

### Added

- The wiki's *Vaults and Loot* page lists where every NeroRuins item comes from.
- A data check keeps relics, keycards, data shards, vault and puzzle blocks, reinforced walls and spawn eggs
  uncraftable, and keeps the unbreakable fixtures from dropping themselves.
- `tools/gen_recipe_unlocks.py` is ready for the first recipes (it generates their recipe-book unlocks;
  `--check` verifies). NeroRuins still adds no recipes.

### Changed

- **A mined Log Terminal drops Survey Hull** instead of an empty terminal, which kept no log.

## [0.5.0-beta.1] - 2026-11-08

The ruins arrive: six structure families, puzzles, guardians, vaults, relics and expedition tools. Requires
**Neroland Core 1.17.4**. This is a beta: everything below is built and covered by automated tests, but
most structures have not yet been played through in a survival world. Please report anything that breaks.

### Added

- **Six ruin families**, each a hub with seeded satellite structures, so layouts, room choices and
  outlying pieces differ between worlds but stay the same for a given seed. Apart from the Earth bunker,
  they generate in Nerospace's worlds, so install Nerospace to find them (the Halcyon Ark also appears in
  vanilla void worlds):
  - **Survey Bunker** — a hatch-and-ladder shelter on every world, and rarely on Earth's dry land
    (roughly one every 1–1.5 km).
  - **Lattice Temple** — the Architects' precincts. The Lattice Citadel on Nyxara descends two spiral
    wells to a sanctum about 86 blocks below its plaza; complexes on Nyxara and Cindara, wayshrines everywhere.
  - **Halcyon Ark** — the Survey's broken generation ship drifting in the station's void, with a severed
    hull section on Luna.
  - **Survey Lab** — a research complex that goes down: twelve floors under Mars, smaller labs on
    Greenxertz and Glacira, and outposts everywhere.
  - **Colony Field** — a lost colony's sprawl, with its citadel on Glacira and a complex on Greenxertz.
  - **Crash Site** — the half-buried freighter *Meridian* on Cindara with a debris field, and wrecks on
    every moon and planet.
- **Puzzles**, all solvable from clues in the room and randomised per ruin: Ballast Plates (weight),
  glyph sequences with a keypad screen, conduit routing, resonance tuning, three keycard tiers with card
  readers, and relic sockets that hand the relic back. Sealed Doors open when a nearby puzzle is solved.
- **Guardians**: the Sentinel in three marks, with melee and a charged arc shot that never damages
  blocks; the Ruin Spawner, which wakes for nearby players and has a limited budget; and the Arc Grate
  floor trap. Spawn lists are data-driven and include NeroCreatures mobs when that mod is installed.
- **Vault caches** that roll their loot per player. A roll that does not fit in your inventory is held for
  you and delivered exactly when you return. Vaults behind a puzzle stay sealed until it is solved; with
  `first_come` vault mode the solver's roll is reserved.
- **Protected gated rooms**: every room behind a puzzle gate is enclosed in reinforced, unbreakable and
  blast-proof hull or lattice, so gates cannot be bypassed by mining. Shells outside gates stay mineable.
- **Loot tiers 0–4** with nine named relics (one per chapter). Each relic grants a small passive while held;
  the Surveyor's Compass points to your nearest unexplored ruin. Sibling-mod items join the loot only
  when those mods are installed.
- **Expedition Record**, **Expedition Map** and **Survey Scanner**. The map lists the ruins you have
  entered; the scanner gives the direction and rough distance of the nearest ruin, never coordinates.
- **Data logs** placed through the structures in story order, readable from terminals and shards, collected
  in the Codex.
- **Expedition Notes quests** (NeroQuests, optional): 29 quests that walk you through the release — the
  first bunker and log, Sentinels, vaults, puzzles, keycards and relics, finding each ruin family, finishing
  each Codex chapter, and server milestones for claiming each citadel's vault. Completing a Codex chapter now
  opens a progression gate other mods and quest packs can use.
- Blocks: Lattice palette (Latticework, Lattice Floor, Resonance Crystal Block, sixteen Glyph Stones),
  puzzle fixtures, reinforced variants, and a facing Log Terminal.
- Commands for operators: `/neroruins gallery [family]` builds a showcase of the mod's blocks, items,
  Sentinels and structure pieces, and `/neroruins bench <structure> [samples]` measures generation cost.
- `/neroruins privacy export` now also lists held vault rewards and your Expedition Record.

### Changed

- Now requires Neroland Core 1.17.4 or later, which reports incomplete player-data erasure.
- Survey Bunker hubs sit deeper, so rooms on slopes stay buried and the hatch still reaches the surface.
- The Codex checks client support before sending its screen payload and explains when the client cannot
  receive it.

### Privacy

- New personal data (held vault rewards, the Expedition Record) is included in export and in Core's
  erasure. Expedition positions are dropped after `privacy.expeditionRetentionDays`.

### Not yet included

- Most structures have not been walked end to end in survival; generation cost is measured and within budget.
- Per-world decay for most families, NeroAgriculture planters in colony farms, named cemetery markers,
  an Ark cryopod block, uses for the Reach Thermal Core and Rootglass Vessel, an admin placement command,
  the NeroLink link module and companion-app pages, and push notifications.
- The `guardians.enabled`, `traps.enabled`, `privacy.archiveRetention` and `pushNotifications.enabled`
  settings are reserved and have no effect yet.

## [0.4.1-alpha.1] - 2026-10-31

### Changed

- Release uploads now target CurseForge and GitHub Releases only.
- Removed automatic project description and gallery uploads.
- Renamed the website overview source to `art/description.md` and refreshed public documentation links.

## [0.4.0-alpha.1] - 2026-10-30

Builds for Minecraft 1.21.x. Requires Neroland Core 1.17.0.

### Added

- **Minecraft 1.21.x builds** on NeoForge, Fabric and Forge, next to the 26.1.2, 26.2 and 26.3 builds: one
  build each for 1.21.1, 1.21.4, 1.21.5, 1.21.8 (also runs on 1.21.7), 1.21.10 (also runs on 1.21.9) and
  1.21.11. The 1.21.x builds need Java 21. Everything works the same on every version.

### Changed

- Now requires Neroland Core 1.17.0 or later.

## [0.3.0-alpha.1] - 2026-10-11

Progression seams and a quest pack, ahead of the structures. Requires **Neroland Core 1.15.0**. No
gameplay content yet: the quests below become completable once ruins, vaults, puzzle doors, guardians
and relics exist.

### Added

- **NeroQuests quest pack.** Ships chapter `neroruins:expedition_notes` "Expedition Notes", 7 quests
  (5 player, 2 server-scope world-log), that appears in the quest book when NeroQuests is installed;
  inert otherwise, no dependency. Quests read the record gates and channel below, plus a
  `collect_item` on the `neroruins:relics` tag. Rewards are experience, a few plain items and two
  `mod_hook` rewards.
- **Record gates** (`data/neroruins/neroland_gates/`, player scope, no `requires`, never checked for
  access): `first_log`, `first_vault`, `puzzle_solver`, `temple_cleared`, and the hook gates
  `hook/reveal_ruin` and `hook/unlock_log`.
- **`progression.RuinMilestones`** — the one place future structure code reports progress:
  `firstLog` / `firstVault` / `puzzleSolver` / `templeCleared(ServerPlayer)` open the record gates, and
  `vaultClaimed(server, structureTypeId)` counts claimed vaults per structure type and fires the
  threshold channel **`neroruins:vault_claimed`** (scope = structure type id, rungs 1 / 10 / 50) on
  Neroland Core's bus. Counts persist in the new `neroruins:vault_ledger` saved-data store, loaded
  through Core's crash-safe `SavedDataRecovery`.
- **`progression.QuestHooks`** — listens on Core's gate events for the two hook gates, delivers to the
  online player (or on their next join, via each loader's player-join hook) and re-arms the gate.
  Placeholder effect until the content exists: one translatable chat line per hook. The survey-map
  (`reveal_ruin`) and lore-archive (`unlock_log`) effects land with the structures.
- **`lifecycle.ServerState`** — records the running server from each loader's start/stop events so
  common code reacting to Core events can find it (and forgets it between single-player worlds).
- Item tag `neroruins:relics` (empty until relic items exist) and the mod's first `en_us.json`.
- Wiki page [`Expedition-Notes.md`](wiki/Expedition-Notes.md).

### Changed

- Neroland Core pin `1.13.0` → **`1.15.0`** (offline-capable `ProgressionGates.open/close/isOpen` and
  sourced `ThresholdEvents.fire`); the loader manifests' floor follows it automatically.
- Privacy: no new personal data. Personal milestones live in Core's player-scope gate store (covered
  by Core's privacy notes and erasure hook); the vault ledger holds structure type ids and counts
  only; the channel scope is a structure type, never a player or a position. `PRIVACY.md` notes it.

## [0.2.0-alpha.1] - 2026-09-24

EMI compatibility. No gameplay, id, tag or config change.

### Added

- **EMI support.** NeroRuins adds no recipes of its own, so nothing needed a plugin. The build now
  compiles against the community EMI Unofficial Port (Unstable), the only EMI build for Minecraft 26.x,
  and dev clients load it with `-PwithEmi` (default runs stay JEI-only). EMI stays optional.

## [0.1.0-alpha.1] - 2026-09-20

Minecraft **26.3** support. No gameplay, id, tag or config change.

### Added

- **Minecraft 26.3** as a new Stonecutter node on every loader — NeoForge `26.3.0.7-beta`,
  Forge `26.3-66.0.2` and Fabric (fabric-api `0.161.0+26.3`, NeoForm `26.3-1`) — built alongside
  26.1.2 and 26.2, so every release now ships **nine** loader × version jars.

### Changed

- VS Code run/debug configurations (`.vscode/launch.json`, `.vscode/tasks.json`) gain the three
  26.3 cells; the "Build all" task now builds all nine.
- CI (`multiloader.yml`, `publish.yml`) builds, attaches and publishes the 26.3 jars.
- JEI pins moved to the newest published builds on each Minecraft version: `29.40.0.101` (26.1.2), `30.35.0.223` (26.2) and `31.3.0.18` (26.3). Compile-time API only — JEI remains a soft dependency and the shipped jar gains no hard requirement.

### 26.3 port notes

- Build: the shared `common/` Java source is now preprocessed by Stonecutter for every non-active node (`stonecutterProcessCommon`), so common code can carry `//? if >=26.3 {` blocks, and `common/src/main/resources-<mc>` overlay folders are merged over the shared resources for matching nodes (`mergeCommonResources`). The active node still compiles the raw `common/` folder.
- Build plugins aligned with Neroland Core: ModDevGradle `2.0.147` (the older 2.0.141 cannot set up NeoForge 26.3), ForgeGradle `7.0.40`, Stonecutter `0.9.8`.
