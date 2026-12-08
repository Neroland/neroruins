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

Build ordinary family galleries in a flat, empty area: they clear the space they use. For Frontier Recovery, the command checks for an empty area instead.

## Frontier Recovery test range

1. On NeroSpace Mars, find empty ground away from landing pads, other oxygen equipment and terraformed terrain. In Creative, run `/neroruins gallery recovery` from the northwest corner.
2. Turn on **PANEL POWER** and **OXYGEN SUPPLY**. The adjacent Core Creative Battery runs the real NeroSpace Oxygen Generator. Right-click the lab panel to see power, air, and the current objective. Once pressurised, the same click starts commissioning.
3. After the startup lights, right-click the panel for the rover bearing. Follow the lit strip and right-click the Black Box. You can also right-click with a **Survey Scanner** to test the signal. Return and right-click the lab panel to decode.
4. Right-click the panel again to play the crew echo. Follow the footprints and hold sneak at the marked vent, even with a scanner in hand. The entrance display shows the fossil you would earn in survival. Sneak-right-click the lab panel to preview resupply. Switch either input off and back on to test a recovery without losing your progress.
5. Return to the exact starting block and run `/neroruins gallery clear recovery`. Clear requires the origin marker and both gallery vaults. It removes matching gallery blocks and labels, not other entities or unrelated blocks. Galleries made by older draft versions have no origin marker; clear refuses to erase them.

The range uses real NeroSpace oxygen, but it is isolated from survival claims, item exchanges, and progression. It does not test natural Mars structure placement. The command refuses to build without NeroSpace or outside Mars.

[Home](Home.md)
