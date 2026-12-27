# Configuration

Settings live in `config/neroruins.properties`, created on first launch.

| Key | Default | Effect |
| --- | --- | --- |
| `telemetryEnabled` | `true` | Anonymous error reports (client-local). See [Privacy](Privacy.md). |
| `worldgen.bunker.enabled` | `true` | Generate Survey Bunkers (Earth and planets). |
| `worldgen.latticeTemple.enabled` | `true` | Generate Lattice Temples. |
| `worldgen.halcyonArk.enabled` | `true` | Generate the Halcyon Ark. |
| `worldgen.surveyLab.enabled` | `true` | Generate Survey Labs. |
| `worldgen.colonyField.enabled` | `true` | Generate Colony Fields. |
| `worldgen.crashSite.enabled` | `true` | Generate Crash Sites. |
| `loot.relicRarity` | `1.0` | Multiplier for relic drop chances, `0.25`–`4.0`. See [Vaults and loot](Vaults-and-Loot.md#relic-drop-rate-the-shared-balance-lever). |
| `loot.chartFragmentChance` | `0.25` | Chance, `0.0`–`1.0`, that a vault claim also holds one NeroMaps chart fragment (NeroMaps installed only); `0` turns them off. See [Vaults and loot](Vaults-and-Loot.md#chart-fragments-with-neromaps). |
| `trail.enabled` | `true` | The [Precursor Trail](Precursor-Trail.md): trail vaults hold Starlogs and relics, terminals decode Starlogs and shards. |
| `trail.atmosphereCoreRadius` | `24` | Radius, `4`–`64` blocks, of a working Atmosphere Core's air (Nerospace only). |
| `trail.atmosphereCoreEnergyPerTick` | `20` | Energy per tick, `1`–`10000`, an Atmosphere Core spends while it runs on power before its vault is opened. |
| `trail.precursorRelicChance` | `0.35` | Chance, `0.0`–`1.0`, that a trail vault from Luna to Titan also holds its Precursor relic. |
| `relics.rebreatherRadius` | `2` | Radius, `1`–`3` blocks, of a held Precursor Rebreather's air (Nerospace only). |
| `relics.gravityAnchorKnockbackResistance` | `0.5` | Knockback resistance, `0.0`–`1.0`, a held Gravity Anchor adds. |
| `relics.gravityAnchorGravityBoost` | `0.35` | Extra gravity, `0.0`–`1.0` (a share of normal), a held Gravity Anchor gives on a low-gravity world (Minecraft 1.20.5 and later). |
| `relics.rolledEnabled` | `true` | [Rolled relics](Relic-Bench.md): winners of a sealed site get one, and a held one gives its bonuses. |
| `vaults.enabled` | `true` | Allow vault claims. |
| `vaults.mode` | `per_player` | `per_player`, `first_come` or `timed(hours)`. See [Puzzles](Puzzles.md#vault-modes). |
| `archive.keepShards` | `false` | Keep data shards after reading them. |
| `privacy.recordDiscoveryPositions` | `true` | Store the hub position of ruins a player enters in their own Expedition Record. |
| `privacy.expeditionRetentionDays` | `365` | Days to keep discovery positions, and days after a player's last sealed site to keep their sealed site record with any items still waiting for them; `0` keeps both until erasure. |
| `privacy.claimRetentionDays` | `0` | Days to keep vault claims; `0` keeps them until erasure. Expiring a claim makes that vault claimable again. |

Turning a family off stops new generation; ruins already generated stay in the world.

These keys are present but have **no effect yet**: `guardians.enabled`, `traps.enabled`,
`privacy.archiveRetention` and `pushNotifications.enabled`.

Spawn tables, loot tables, biome tags and structure placement are data and can be changed with data packs.

## Sealed sites

All of these are server settings. See [Sealed Sites](Sealed-Sites.md).

| Key | Default | Effect |
| --- | --- | --- |
| `runs.enabled` | `true` | Allow new sealed sites. Sites that are already open can be finished. |
| `runs.maxActive` | `8` | How many sites may be open at once, `1` to `64`. |
| `runs.partySize` | `4` | Players per site, `1` to `16`, counting whoever opened it. |
| `runs.timeLimitMinutes` | `60` | How long a site stays open, `5` to `600` minutes. |
| `runs.emptyMinutes` | `5` | How long a site with nobody inside stays open, `1` to `60` minutes. |
| `runs.wardenHealthMultiplier` | `1.0` | The Warden Sentinel's health, `0.25` to `4.0` times normal. Minecraft caps health at 1024. |

[Home](Home.md)
