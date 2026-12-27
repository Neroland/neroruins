# Privacy

NeroRuins keeps only what its features need, keeps it in the world save, and lets every player export and
erase their own data. It is designed to meet the GDPR (EU) and POPIA (South Africa). The full disclosure,
including error reporting, is in the repository's `PRIVACY.md`.

## What is stored, per player

| Store | What it holds | How long |
| --- | --- | --- |
| Archive | your UUID, each log ID you have read, and when you first read it | until erasure, or Neroland Core's inactivity purge |
| Vault claims | your UUID, the vault's world and position, and when you claimed it | until erasure, or `privacy.claimRetentionDays` if set |
| Held vault rewards | your UUID, the vault's world and position, its loot table, when the roll was made, and the held items | until delivered, or erased with your claims |
| Expedition Record | your UUID and, for each ruin you entered, its type, family, size, world, when you first entered, and the hub position; plus up to 16 Precursor Trail charts (ruin type, world, position, when charted) | entries until erasure; positions dropped after `privacy.expeditionRetentionDays` (default 365), or never stored if `privacy.recordDiscoveryPositions=false`; a chart is dropped when you enter its ruin, when its retention runs out, or on erasure |
| Sealed sites | once you enter a [sealed site](Sealed-Sites.md): your UUID, your best tier, how many sites you cleared, when you last went in, and any items kept for you. While you are inside, also the way back: the world, position and direction you came from, and whether you died there. An open site keeps the UUIDs of its party, its tier and its gate's world and position | the open site is deleted when it closes; your way back when you are home again; the rest (and a way back you never took) after `privacy.expeditionRetentionDays` (default 365) since your last site, or on erasure |

None of these stores your name. Ruin positions are shown only to you (Expedition Map). The Surveyor's
Compass works from your own record in memory and stores nothing. Progression milestones live in Neroland
Core's progression store, covered by Core's own privacy page. A world-level vault ledger counts claims per
ruin type only — never who or where.

With a Neroland map mod installed, your discovered ruins (and which you claimed a vault at) and their rooms also
appear on your own map only. Room shapes are read from the world and kept in memory until the server stops; they
are world data and say nothing about who visited. Chart fragments from vaults name no player and are never drawn
from anyone's expedition record.

With the NeroLink bridge installed, the companion app shows your own archive, expeditions, vault counts,
sealed sites and milestones, without any coordinates and to you only. It stores nothing new. See [NeroLink](NeroLink.md).

## Your rights

- **See your data:** `/neroruins privacy export` writes your archive, read times, vault claims, held rewards,
  Expedition Record and sealed site record to `neroruins-exports/<your UUID>.json` in the world folder. The server operator can
  read that file. A new export replaces the old one.
- **Erase your data:** `/neroland data eraseme` (Neroland Core) removes your NeroRuins data (archive, claims, held
  rewards, Expedition Record, sealed site record with any items kept for you, and your export file) together with your
  data in other Neroland mods. If you are inside a sealed site, you are brought home first. If any part cannot be
  erased, Core reports that the erasure was incomplete so it can be retried.

## Error reporting

Anonymous error reports (no IP, name, UUID, coordinates or world data) go to Sentry in the EU. On by default;
set `telemetryEnabled=false` in `config/neroruins.properties` to opt out.

[Home](Home.md)
