# Using NeroLink

NeroRuins registers a link module with Neroland Core's `NeroLinkRegistry`. The **NeroLink** bridge mod serves it to
the NeroLink app; without the bridge the module is registered but nobody reads it. NeroRuins needs no NeroLink
classes: it depends only on Core's `link` API. The module is registered last in `NeroRuinsCommon.init()`, inside a
try/catch, so a link problem never stops the mod loading or reaches gameplay.

- **Module id:** `neroruins`, schema **1**.
- **Kind:** snapshot only. No actions, no events, no alerts and no push.
- **Scope:** every player section is the **requesting player's own** records, read by their UUID from the stores
  NeroRuins already keeps. Never another player's records, UUID or name, never a server-wide list of ruins,
  vaults or finders, and **no coordinates at all**, not even the requester's own. `catalogue` is static mod data.
- **Stores:** none new. The module reads `PlayerArchive`, `ExpeditionRecord`, `ClaimLedger` and the player's
  Neroland Core record gates, and keeps nothing itself, so erasure through Core's `PlayerDataErasure` needs no
  extra wiring: an erased player reads as having nothing.
- **Requires:** the Core version pinned in `gradle.properties` (the link API has been in Core since 1.4).

## Snapshot sections

| Section | Contents |
|---|---|
| `catalogue` | `families` (`id`, `key`, English `name`, discovery `gate`), `size_classes` (`id`, `key`), `loot_tiers` (`tier` 0-4, `id`, `name`, `loot_table`), `codex_chapters` (`id`, `title_key`, `logs`, `gate`) and `total_logs`. The same for every player. |
| `archive` | `logs` (`id`, `chapter`, `key`, `read_at` in epoch millis), `chapters` (`id`, `read`, `of`, `complete`), `logs_read`, `total_logs`, `chapters_complete`. |
| `expeditions` | `discoveries` (`structure`, `family`, `size_class`, `dimension`, `first_seen`), oldest first, plus `per_family` counts and `total`. The hub position is never sent. |
| `vaults` | `claimed`, `claimed_per_dimension`, `last_claimed_at` (only when there is a claim), `held_rewards` and `held_per_dimension`. No position, loot table or item. |
| `milestones` | `gates` (`gate`, `open`) for `first_log`, `first_vault`, `puzzle_solver`, `temple_cleared`, `discovered/<family>`, `codex/<chapter>`, `trail/<world>` and `trail/complete`, plus `open` and `total`. The quest `hook/` gates are not listed. |

Unknown sections, and a request with no player, answer `{}`. A section that fails answers `{}` and is logged by
section name and exception class only.

## Changing the module

- Bump `RuinsLinkModule.SCHEMA_VERSION` whenever a section's shape changes, and update this page and
  `wiki/NeroLink.md`.
- Keep every player section scoped through `RuinsLinkSource`, which only takes the requesting player's UUID.
  `link/RuinsLinkTest` checks that only the asker's rows are read and that no coordinate, UUID or held item is
  written.
- A new action or event needs its own privacy review first: the module is deliberately read-only.
