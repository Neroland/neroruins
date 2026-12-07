# Survey Lab

A Survey research complex that goes **down**: a small building on the surface over a ladder shaft and
stacked underground levels, each two floors deep.

## Where it generates (requires Nerospace)

| Size | Where | Depth |
| --- | --- | --- |
| **Citadel** | Mars (canyons, dunes, polar). Rare. | 12 floors, about 90 blocks |
| Complex | Greenxertz and Glacira | 6 floors |
| Outpost | every moon and planet | 2 floors |

## The citadel

Six levels, each with its own theme — **admin, labs, specimen, server, reactor and the sample vault**. On
every level you climb down into an approach, pass outer rooms, wake a Ruin Spawner and solve a gate; the
vault and the only ladder down are behind it. The lower floor of each level holds inner rooms.

- Gates are mostly **card readers**: the Survey card is found at the surface, the Security and Command
  cards on the levels above the readers that need them.
- The server level has a **conduit-routing** gate; the specimen level adds a vault sealed by **Ballast
  Plates**; the bottom level uses a **glyph-sequence** lock. Below it, a sanctum holds the chapter's last
  log and a **relic socket**.
- If a level fails to fit, the shaft ends in a cave-in rather than an open hole.
- Satellites: an antenna field, a motor pool and a half-buried reactor annex.

The complex is a shorter version (admin, server and sample levels); outposts are a hut over one level.

## Frontier Recovery (Mars pilot)

The **Sample Vault** on the bottom level of the Martian Citadel doubles as a recovery panel.
The Complex, Outpost, relic vault and gallery copies are not recovery sites. Existing Citadels
work without regenerating chunks.

1. Solve and claim the Sample Vault. Use the vault normally to access its loot, as before.
2. Feed a redstone signal into the vault (a lever on an adjacent block works) and set up a
   Nerospace oxygen source so the space immediately above the vault is breathable. A suit protects
   you but does not supply the lab.
3. With both hands empty, sneak-use the vault to commission it. Bring back **8 raw hematite**
   and sneak-use it again for the site's one **O₂ Reclaimer** (a suit upgrade).
4. After the first analysis, the lab exchanges **16 raw hematite for 2 hull plating** on
   subsequent visits. The signal and breathable air must still be present. No samples are
   consumed if the output will not fit.

Commissioning and first analysis are shared for that physical vault and persist across restarts.
On a multiplayer server, the player who has successfully claimed the vault can commission it;
after that anyone with access to the room can use the lab. This feature needs a Nerospace build
with the breathable-zone check (verified in 2.13.0). Missing or incompatible Nerospace leaves
regular vaults unchanged. This adds no tracking or network requests.

## Guardians

Each level has its own spawner before the gate. Rogue Androids from NeroCreatures appear first when that
mod is installed ([Guardians](Guardians.md)).

## Protection

Everything below the first gate is enclosed in Reinforced Survey Hull, including a reinforced slab between
each level's floors, so levels cannot be dug into from the approach or from above. Surface buildings and
satellites are mineable.

[Home](Home.md)
