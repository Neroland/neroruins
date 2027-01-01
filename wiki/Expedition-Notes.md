# Expedition Notes (progression and quests)

NeroRuins reports what explorers do through **Neroland Core** progression signals, and ships a quest
chapter for **NeroQuests** that reads them. NeroQuests is optional: without it the quest files are inert.

## The quest chapter

When NeroQuests is installed, the chapter **Expedition Notes** appears in the quest book. Its quests follow
an expedition from the first bunker to the Lattice's last room:

- **First steps** — find a Survey Bunker, read your first data log, defeat a Sentinel.
- **Ruin craft** — open a locked vault, solve a puzzle door yourself, find a keycard, recover a relic and
  then three.
- **The families** — enter each kind of ruin: Lattice Temple, Halcyon Ark, Survey Lab, Colony Field and
  Crash Site.
- **The story** — complete each chapter of the Codex by archiving all six of its logs.
- **Server milestones** — shared quests that complete when someone on the server claims the first vault
  anywhere, fifty vaults of one ruin type, and the vault of each family's citadel.

Rewards are experience and expedition gear. The book shows each quest's objective and reward.

A second chapter, **The Precursor Trail**, follows the seven Starlog decodes in trail order (Luna to Pluto),
then claiming the Origin Vault, with a side quest for bringing back a Precursor relic. Its rewards are
experience. See [The Precursor Trail](Precursor-Trail.md).

A third chapter, **Sealed Sites**, has six quests: build a Precursor Gate, make your first key, clear a site, clear one of
tier 3 and one of tier 5, and bring a rolled relic to a Relic Bench. Its rewards are experience, a spare Expedition
Key I and data shards. See [Sealed Sites](Sealed-Sites.md).

With **NeroTrophies** installed you can also earn three trophies: Site Breaker (your first site), Deep Diver (tier 3)
and Warden of Wardens (tier 5).

## Trophy Seasons

On a server that runs **NeroTrophies'** Trophy Seasons, a season can draw these challenges:

| Challenge | What counts |
| --- | --- |
| Clear sealed sites | you are inside when the Warden falls |
| Claim vaults in ruins | you take what is in a puzzle vault |
| Solve puzzles in ruins | you open a lock in a ruin or a sealed site |
| Discover ruins | you enter a ruin that is not in your Expedition Record yet |

The season also keeps the fastest sealed site, and the fastest of tier 3 or higher. The time runs from the moment the site
opens. Galleries and the demo world do not count.

## Personal milestones

Player-scope record gates in `data/neroruins/neroland_gates/`. They record that a player did something;
they never lock anything (vault locks and puzzle doors keep their own logic).

| Gate | Opens when |
| --- | --- |
| `neroruins:first_log` | you read a data log for the first time |
| `neroruins:first_vault` | you claim a vault that was sealed behind a puzzle |
| `neroruins:puzzle_solver` | you solve a puzzle |
| `neroruins:codex/<chapter>` | you have archived all six logs of that chapter |
| `neroruins:trail/<world>` | you decode that world's Starlog ([Precursor Trail](Precursor-Trail.md); `luna`, `mars`, `cindara`, `nyxara`, `europa`, `titan`, `pluto`) |
| `neroruins:trail/complete` | you claim the Origin Vault on Pluto |
| `neroruins:first_site_cleared` | you are in a sealed site when its Warden falls |
| `neroruins:site_tier_3` | the same, at tier 3 or higher |
| `neroruins:site_tier_5` | the same, at tier 5 |

## World milestone

`neroruins:vault_claimed` fires on Core's threshold channel each time the number of claimed vaults of one
**ruin type** reaches 1, 10 or 50 in a world. Its scope is the ruin type (for example
`neroruins:lattice_temple`) and its value the new count. It never carries a player, a UUID or a position:
it says how much has been plundered, never where or by whom.

## Tags for other mods

- `neroruins:relics` — the nine relics.
- `neroruins:precursor_relics` — the three Precursor relics (Rebreather, Gravity Anchor, Origin Lodestar).
- `neroruins:rolled_relics`: the three relics with random bonuses (Lattice Sigil, Resonant Idol, Warden's Splinter).
- `neroruins:keycards` — the three keycards.
- `neroruins:sentinels` (entity types) — the three Sentinel marks.
- `neroruins:family/<family>` (structures) — every structure of a ruin family, for example
  `neroruins:family/survey_lab`.

[Home](Home.md)
