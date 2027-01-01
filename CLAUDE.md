# Project context for AI coding agents — neroruins

> Modrinth is temporarily being removed from the upload and is no longer being referenced. Avoid making references to modrinth.

> This and `AGENTS.md` are kept identical; update both together.

## The mod

- **NeroRuins** — part of the Neroland sci-fi Minecraft mod ecosystem, built on **Neroland Core**.
  It ships six ruin families, puzzles, guardians, vaults, the data-log archive and expedition tools
  (see `README.md` and `wiki/`); add shared content under `common/` and wire it through each loader entry point.
- **NeroLink link module** (`common/.../link/`, `USING-NEROLINK.md`): snapshot only, schema 2, registered LAST in
  `NeroRuinsCommon.init()` and swallowing its own failures. Every player section reads only the requester's own
  rows through `RuinsLinkSource`; never a coordinate (not even the requester's own), a UUID, a name or another
  player's records. It stores nothing; bump `RuinsLinkModule.SCHEMA_VERSION` on any section shape change.
- **Progression seams already exist** (`common/.../progression/`): structure code reports milestones
  through `RuinMilestones` (record gates + the `neroruins:vault_claimed` channel, scope = structure
  type, never coordinates); `QuestHooks` handles the quest pack's `mod_hook` rewards. The NeroQuests
  pack under `data/neroruins/neroquests/` is inert data — **never add a dependency on NeroQuests**.
- **Map layers** (`common/.../map/`, Core map API): `neroruins:ruins`, `neroruins:expedition_target` and (0.10.0)
  `neroruins:rooms` — one `MapArea.Rect` per structure piece with `withHeight(minY, maxY)`, only for positioned hubs in
  the viewer's OWN Expedition Record (`RoomPlans` pure rules, `RuinRooms` reads loaded chunks with `getChunkNow` only
  plus an in-memory cache cleared in `ServerState.serverStopped`). Never load a chunk for the map.
- **Chart fragments** (0.10.0, `loot/ChartFragment*`): with `neromaps` loaded (resolved once at init) and
  `neromaps:chart_fragment` in the item registry, `VaultRewardService.roll` may add one fragment
  (`loot.chartFragmentChance`). Target = an already generated complex hub (`START_PRESENT` only) of the same or next
  size class, never the vault's own; data follows NeroMaps' "Chart fragments" contract (`ChartFragmentRules`, pure and
  tested); the stack is written by id through `ItemStack.CODEC` (`ChartFragmentItem`). No NeroMaps class, no
  reflection, no manifest entry, no player in the data.
- Mod id: **`neroruins`** (matches the registry namespace + every loader manifest). Package root:
  `za.co.neroland.neroruins`. Author: **Neroland**.
- **Precursor Trail** (0.12.0, `trail/`): Starlogs chart the next world's headline ruin into the player's own Expedition
  Record; record gates `neroruins:trail/<world>` + `trail/complete`; Atmosphere Core and Precursor relics reach Nerospace
  only through `compat/nerospace/NerospaceBridge` (compileOnly on Nerospace's public `api` package, `isModLoaded` guard,
  never reflection). Host-world palettes: `worldgen/palette/` + `data/<ns>/neroruins/host_palettes/`.
- Version: **0.18.0** (`mod_version` in `gradle.properties` is the source of truth). Core pin 1.42.0. 0.18.0 reports deeds
  to Core (`progression/RuinDeeds`, every time, never from a gallery or exhibit; an id is never renamed) and ships season
  challenges for NeroTrophies as data (`data/neroruins/neroland_seasons/`, `SeasonDataTest`). 0.16.0 adds sealed
  sites (see "Sealed-site invariants"). 0.15.0 added
  `demo/NeroRuinsDemoModule`, the exhibit for Core's Nero Mods Demo world (`>=26.3` only; it places ruin templates
  through `GalleryCommands.pieceSettings`, so a changed `puzzle_glyph`, `puzzle_conduit`, `lattice_temple_spire_0` or
  `bunker_antenna_dish` changes the exhibit; check it with `:fabric:26.4.1:captureDemo`). Its vaults are exhibit copies
  (`VaultCacheBlockEntity.exhibitOnly`): never a claim row, reservation or milestone for a visitor.
- **Development and runtime acceptance target: MC 26.3** on all three loaders.
- Targets **MC 1.20 through 26.4.1** (`mc_versions`) on **NeoForge (1.20.2+), MinecraftForge/Forge (all but 1.20.5, which
  has no Forge release), and Fabric** → **60 cells**, the same matrix as Neroland Core. **Java 17** for 1.20-1.20.4, **Java 21** for
  1.20.5-1.21.x, **Java 25** for 26.x.
  Mappings = official Mojang names (26.x ships de-obfuscated; 1.21.x Fabric is remapped). Source is written
  for 26.x; older lines use `//?` blocks and the `legacyRenames` list in `stonecutter.gradle.kts`.

## Sealed-site invariants (0.16.0)

`gate/` (ring, core, keys), `run/` (sites), `relic/` (rolled relics, bench), `guardian/Warden*` (boss). Player docs:
`wiki/Sealed-Sites.md`, `wiki/Relic-Bench.md`.

- **The way back comes first.** Save a player's way back before moving them into `neroruins:sealed_site`. Anyone found in
  that world without an open site of their own goes home. A site is taken down only once everybody is out and the items
  lying in it are stored.
- **The layout is pure.** `SitePlan` works it out from the key's seed and tier alone. Never save it, and keep it stable:
  a changed plan changes sites that are open across an update. `RunRules`, `WardenRules`, `RelicBonus` and `RelicRolls`
  hold the numbers and are unit-tested.
- **Chunks.** A plot is force-loaded only while its rooms are placed or cleared, one room a tick.
- **One player store.** `RunLedger` (`neroruins:runs`) goes through Core's `SavedDataRecovery` and has erasure, export and
  retention (`privacy.expeditionRetentionDays`). Never log a member, a gate position or a seed.
- **Doors open from the entry side.** Every room on the way must be solvable with what is in it or before it.
- **A spawner in a site is tied to its room** (`RuinSpawnerBlockEntity.prepare`): who wakes it and what holds it off is
  counted in that room only, or a guard room could stall on Sentinels next door.
- **Records only.** `first_site_cleared`, `site_tier_3` and `site_tier_5` are never read for access.
- **Exhibits.** The gate and Warden in the gallery and demo world are for show (`exhibitOnly`): no site, no store row.
- **Link.** The `runs` section carries no place, seed, run id or other player.
- **Rooms are generated.** Edit `tools/sealed_site_layout.py` (`--check`), then run `tools/build_templates.py`; art comes
  from `tools/gen_sealed_site_art.py`. `:fabric:26.4.1:playSites` plays whole sites in a real client
  (`-Psites=1,4,5,death,left,restart` picks parts).

## Working rules

- **Keep responses concise and direct** — minimal verbosity, minimal formatting.
- **POPIA & GDPR**: keep all logging/telemetry/scripts compliant — only public version strings, never
  personal data; minimise data, set retention limits, support export/erasure and opt-out.
- **NEVER commit or push automatically.** Leave changes **staged**; the developer reviews and commits
  with native git (the source of truth).
- **Use relative paths only** — never hard-code machine-specific absolute paths in committed files.
- **Never run commands against production databases.** Treat any DB command as illustrative.

## Repo layout — flattened cross-loader build

- **The build IS the repo root.** `common/` (shared source spliced into every node), `neoforge/`
  (ModDevGradle), `forge/` (ForgeGradle), `fabric/` (Fabric Loom). Root build files: `settings.gradle.kts`,
  `stonecutter.gradle.kts` (the REAL root build script — Stonecutter repoints `buildFileName` here; the root
  `build.gradle.kts` is inert, kept only so Dependabot finds the Gradle project), `gradle.properties`, `gradlew`, `gradle/`. Every build script is **Kotlin DSL**
  (`.gradle.kts`); each loader's `build.gradle.kts` is the central script for all of its nodes.
- **Version/loader axis = Stonecutter.** Each loader×MC is a real node `:<loader>:<mc>`
  (`:fabric:26.1.2 :fabric:26.2 :fabric:26.3 :neoforge:26.1.2 :neoforge:26.2 :neoforge:26.3 :forge:26.1.2 :forge:26.2 :forge:26.3`). `common` is
  NOT a node — its source is spliced via `rootProject.ext.commonJava` / `commonResources`. Dependency pins
  live in `gradle.properties` as `*_version_<mc>` keys; `mc_versions` lists every Minecraft line, 1.20 through 26.4.1.
- **Version-specific code in `common/`.** Non-active nodes run `common/` through Stonecutter (`stonecutterProcessCommon`), so shared code uses the same `//? if >=26.3 {` blocks as the loader `src/` trees. Keep the files in the vcsVersion state, and never put a `*/` inside a disabled block. Datapack files whose format differs by version go in `common/src/main/resources-<mc>/`, which is merged over `common/src/main/resources` for every node at or above `<mc>` (`mergeCommonResources`).
- **Shared build conventions.** The scripts apply the `za.co.neroland.*` convention plugins from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle) (`settings`, `controller`, `neoforge`, `forge`,
  `fabric`) and hold only what this mod does differently, through the `neroland { }` extension. Change shared build
  behaviour in neroland-gradle, not here; plugin and loader-tool versions are pinned there.

## Build & verify

- Build the cells with the Gradle wrapper, e.g. `./gradlew :fabric:26.4:build` or all nine:
  `:neoforge:26.1.2:build :neoforge:26.2:build :neoforge:26.3:build :forge:26.1.2:build :forge:26.2:build :forge:26.3:build
  :fabric:26.1.2:build :fabric:26.2:build :fabric:26.3:build`.
- Static analysis: `./gradlew :fabric:26.4:ecjCheck` (the VS Code Problems panel, via `tools/ecj.prefs`).
  The task only FAILS on errors.
- Recipe-book unlocks: after adding or changing a recipe, run `python tools/gen_recipe_unlocks.py`; `--check` fails on a missing, stale or orphaned unlock.
- A Cowork agent sandbox cannot decompile Minecraft — run builds natively (or via the local gradle MCP)
  on the developer's machine.
- **Verify the cells build before marking a task done.** Never sign off on an uncompiled change.

## Conventions (cross-loader)

- **Resources are HAND-AUTHORED in `common/src/main/resources`** — the multiloader does not run datagen.
  Validate JSON after edits.
- **Block textures go through `tools/neroland_style.py`** (`save_block`; `--check`; the generators call it through
  `tools/block_png.py`). It keeps every pixel's colour and only changes shading, with one fixed curve for every texture;
  natural blocks (Glyph Stones and the Resonance Crystal Block here) and see-through ones (the gate's veil) are left as drawn.
  Never run a hue change over a block.
- **Platform seams via ServiceLoader (no Architectury).** Put loader-agnostic code in `common/`; ship one
  impl per loader plus a `META-INF/services` entry. Keep `common/` free of `net.neoforged.*` /
  `net.fabricmc.*` / `net.minecraftforge.*` imports.
- Loader entry points: `NeroRuinsFabric` (+ `NeroRuinsFabricClient`), `NeroRuinsForge`,
  `NeroRuinsNeoForge` — each calls `NeroRuinsCommon.init()` during construction.
- NeoForge/Forge debug tasks use `-PneroruinsDebug`; Fabric Loom honours Gradle `--debug-jvm`.

## IDE (VS Code) run & debug

- Workspace: **`neroruins.code-workspace`** (single-root `"."`). Import the Stonecutter nodes as **static
  Eclipse projects**: `./gradlew eclipse` (live Buildship/Loom import is disabled —
  `java.import.gradle.enabled=false`). Re-run `./gradlew eclipse` after dependency changes, then reload
  VS Code. Per-node Eclipse project names are `neroruins-<loader>-<mc>`.
- **Run/Debug** a cell from `tasks.json` / `launch.json`.

## Wiki — keep `wiki/` updated

- This mod has its own **dedicated wiki** in `wiki/` at the repo root: the player- and
  contributor-facing docs for NeroRuins (features, blocks/items, machines, progression, recipes, FAQ).
- **Whenever you add, change, or remove a feature, update `wiki/` in the same change** — treat the
  wiki as part of "done"; code without a matching wiki update is incomplete.
- One page per topic; keep `wiki/Home.md` as the index that links every page, with relative links
  between pages. Validate Markdown via the gradle MCP `markdown_check` (honours `.markdownlint.json`).
- The wiki is **per-mod** — document only NeroRuins here; cross-mod / ecosystem concepts belong in the
  relevant other mod's own wiki.

## DO NOT

- Commit or push automatically — leave changes staged for the developer.
- Hard-code absolute machine paths in committed files.
- Add loader-specific code to `common/` — use the platform seams.

## Translation workflow

English is the source language for new and changed text. Community translations are intended to be contributed through Weblate; other-language translations are not required when implementing a feature. Preserve existing translations. This supersedes older instructions that require translating every change.
