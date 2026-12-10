# Map layers

NeroRuins offers three layers to any Neroland map mod (for example NeroMaps) through Neroland Core's map API.
It draws nothing itself and needs no map mod; without one, these layers simply do not show.

| Layer | What it shows | To whom |
| --- | --- | --- |
| Ruins | a marker on the hub of each ruin you have entered, labelled with its family and size; a ruin where you claimed a vault is shown as claimed; each ruin a Starlog charted for you, as **Charted by a Starlog** | you only |
| Ruin rooms | the rooms of those same ruins, one area per room with its floor height, so the map can show a ruin floor by floor | you only |
| Expedition bearing | while you hold the Surveyor's Compass, a marker a fixed 96 blocks away in the compass's direction (direction and distance band only) | you only |

## Ruin rooms

- Every room of a ruin you have entered is drawn: your Expedition Record notes a ruin as a whole, not room by
  room. Each room carries its height band, so on NeroMaps the minimap switches to the floor you are on inside a
  ruin, and the world map can show one floor at a time.
- Room shapes come from the ruin's structure data the server already holds while the ruin's area is loaded (as
  it is while you explore it). The server remembers them in memory until it stops, so the rooms stay on your map
  after you leave. Nothing is loaded or generated for the map, and nothing new is saved.
- Small filler pieces are left out, a ruin shows at most 128 rooms and the layer at most the 256 nearest.
- Ruins and rooms need the hub position in your Expedition Record: with `privacy.recordDiscoveryPositions=false`,
  or once `privacy.expeditionRetentionDays` has dropped a position, that ruin is not drawn.

## Precursor Trail

Each ruin a decoded Starlog charted for you is a marker on the Ruins layer until you enter it, and each
[Precursor Trail](Precursor-Trail.md) world you have charted or decoded gets a badge in the map's world list
(**Starlog charted** or **Starlog decoded**). Badges name a world, never a position; both come from your own
record and milestones only.

## Chart fragments

With NeroMaps installed, vaults may also hold chart fragments that lead to another ruin. See
[Vaults and loot](Vaults-and-Loot.md#chart-fragments-with-neromaps).

## Privacy

Each layer reads only your own records. No other player's ruins, rooms, claims or bearing ever reach your map,
and yours never reach theirs. See [Privacy](Privacy.md).

[Home](Home.md)
