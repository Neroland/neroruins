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

## Frontier Recovery

The **Sample Vault** in the bottom room of a Martian Citadel doubles as the lab control panel.
The regular vault is unchanged: right-click it normally to claim the loot. Commissioning is not
available at smaller labs or the relic vault. Operators can rehearse it in the [gallery test range](Commands.md#frontier-recovery-test-range).

1. Solve and claim the Sample Vault. Connect a redstone signal to it, then use Nerospace life
   support to make the block above the panel breathable. A suit alone does not supply the room.
2. With empty hands, sneak-use the panel to commission it. Listen for the startup and watch the
   four amber light strips come on. The panel turns teal and lights the room once the atmosphere is
   stable. If power or air fails, it goes dark and reboots when supplies are restored.
3. The lab reports a weak rover signal. At the Martian surface, **sneak-use a Survey Scanner** for
   a bearing and approximate distance to the nearest wreck. Once the rover's chunk loads, the scanner
   reports a precise bearing and elevation, and tells you when you are directly over the wreck. Normal
   use still finds ruins. Claim the rover's salvage vault to get the **Rover Black
   Box**. If a wreck has already been claimed under your server's vault rules, move into another
   area and scan again for a different rover.
4. Return to the working lab and sneak-use the panel with the Black Box in your inventory. The lab
   decodes the crew's last transmission and issues one **O₂ Reclaimer** per lab. After that, it
   trades **16 raw hematite for 2 hull plating** on return visits: sneak-use a **side face** of
   the panel with both hands empty. A full inventory consumes nothing.
5. **The Last 30 Seconds.** With both hands empty, sneak-use the **top face** of the working panel
   to project the crew's local recording into the room. Stay nearby, watch the two figures, and
   follow the fresh footsteps when the recording ends. Captions point to the next footprint.
6. At the marked floor vent, hold **sneak** for two seconds with both hands empty. The
   **Martian Trace Fossil** is shared loot (one per lab). Place the display back at base;
   breaking the exhibit returns it. You can replay the scene even after a fossil has been found.

The echo only uses clear, loaded floor space on the vault's level; it doesn't add a room or alter
terrain. Leave a walkable path around the panel. If power or breathable air goes out, restore
the lab and restart the recording. The scene itself is temporary, but fossil claims are saved.

Commissioning and decoding progress is shared at the physical vault and survives world restarts.
The player commissioning the lab must have claimed it; anyone who can reach the commissioned panel
can bring the Black Box or trade. The lab keeps its progress through outages. Existing Citadels
remain valid, but older worlds need to explore **new Mars chunks** to find recovery rovers.
No sibling dependency is added; the recovery panel requires a Nerospace build with the breathable-zone
check (present in 2.13.0). No new telemetry or player tracking is added.

## Guardians

Each level has its own spawner before the gate. Rogue Androids from NeroCreatures appear first when that
mod is installed ([Guardians](Guardians.md)).

## Protection

Everything below the first gate is enclosed in Reinforced Survey Hull, including a reinforced slab between
each level's floors, so levels cannot be dug into from the approach or from above. Surface buildings and
satellites are mineable.

[Home](Home.md)
