# Commands

| Command | Who | What it does |
| --- | --- | --- |
| `/neroruins codex` | any player | Opens your archive as a book. |
| `/neroruins codex <log ID>` | any player | Rereads one of your saved logs in chat. |
| `/neroruins codex chapter <chapter>` | any player | Shows a chapter entry once all six of its logs are archived. |
| `/neroruins privacy export` | any player | Writes your own NeroRuins data to a file in the world folder (see [Privacy](Privacy.md)). |
| `/neroruins gallery [family]` | operator (level 2), in creative | Builds a showcase around you: every NeroRuins block, the Ballast Plate targets, all sixteen glyphs, one of each Sentinel mark, every item in frames, and structure pieces. With no family it shows the bunker and puzzle rooms; with a family (`bunker`, `puzzle`, `lattice_temple`, `halcyon_ark`, `survey_lab`, `colony_field`, `crash_site`) it shows that family's pieces. Puzzles in the pieces are seeded and solvable; vaults in the gallery are for demonstration. |
| `/neroruins gallery recovery` | operator (level 2), in creative | On Mars with NeroSpace installed, builds a Frontier Recovery range with an actual Oxygen Generator, lab panel, practice rover, crew echo, and fossil exhibit. |
| `/neroruins gallery clear recovery` | operator (level 2), in creative | Clears the Frontier Recovery test range built from this spot. |
| `/neroruins gallery clear [family]` | operator (level 2), in creative | Removes the gallery built from this spot. Name the same family you built with. |
| `/neroruins bench <structure> [samples]` | operator (level 2) | Measures how long a NeroRuins structure takes to generate in the current dimension, without placing anything. Reports how many sampled positions produced the structure, mean / 95th-percentile / maximum time, piece counts and the largest size. `samples` is 1–256 (default 32). The server pauses while it runs. |
| `/neroland data eraseme` | any player | Neroland Core's erasure request; removes your NeroRuins data along with other Neroland mods'. |

Build the gallery in a flat, empty area: it clears the space it uses.

## Frontier Recovery test range

1. On NeroSpace Mars, find empty ground away from landing pads, other oxygen equipment and terraformed terrain. In Creative, run `/neroruins gallery recovery` from the northwest corner.
2. Turn on **PANEL POWER** and **OXYGEN SUPPLY**. The adjacent Core Creative Battery powers the real NeroSpace Oxygen Generator. Let it fill the area, then sneak-use the panel with both hands empty. Wait for the four startup lights. Turn **OXYGEN SUPPLY** off and let the oxygen dissipate to test an air outage; the panel power switch tests an independent redstone outage.
3. Take a **Survey Scanner** from Creative and sneak-use it for a bearing to **Rover 07**. At the rover,
   sneak-use the vault with empty hands to record the practice Black Box. Return to the panel to decode it.
4. Sneak-use the **top** of the panel to play the crew echo, follow the footprints, and crouch at
   the marked vent to test recovery. The display by the entrance shows the fossil you would earn in survival.
   Sneak-use a **side** to preview the resupply offer.
5. Return to the exact starting block and run `/neroruins gallery clear recovery`.

The range uses real NeroSpace oxygen, but it is isolated from survival claims, item exchanges, and progression. It does not test natural Mars structure placement. The command refuses to build without NeroSpace or outside Mars; clearing an old range remains available.

[Home](Home.md)
