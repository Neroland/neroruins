# Sealed Sites

A sealed site is a ruin the Architects locked away outside the world. You build a **Precursor Gate**, open it with an
**Expedition Key** and walk in. Every key opens a fresh site, so there is always another expedition waiting.

![A Precursor Gate with a Warden Sentinel beside it](https://raw.githubusercontent.com/Neroland/neroruins/main/art/gallery/neroruins_gallery_11_precursor_gate.png)

You can build a gate in any world. Everything for it comes from the Overworld and from Neroland Core: ordinary blocks,
Core's metals, and the data shards you find in ruins such as the [Survey Bunker](Survey-Bunker.md).

## Build the gate

You need 1 **Precursor Gate Core** and 15 **Precursor Gate Frames**. Stand them upright as a ring, five wide and five
high, with the core in the middle of the bottom edge. Leave the three by three opening empty.

```text
F F F F F
F . . . F
F . . . F
F . . . F
F F C F F
```

F is a frame, C is the core. Use the core with an empty hand and it tells you how many frames are missing or in the way.

| Part | Recipe |
| --- | --- |
| Precursor Gate Frame (makes 4) | 4 Polished Deepslate in the corners, 4 Nero Alloy Plates on the sides, the middle empty |
| Precursor Gate Core | 4 Polished Deepslate in the corners, 2 Plasma Glass top and bottom, a Starsteel Ingot left and right, a Block of Amethyst in the middle |

The core and frames need an iron pickaxe or better to pick up again.

You can also find a **ruined gate**. Every new [Lattice Citadel](Lattice-Temple.md#the-ruined-gate) has one on its plaza
that is short of two or three frames.

## Expedition Keys

![The five Expedition Keys, the three rolled relics and the Relic Bench](https://raw.githubusercontent.com/Neroland/neroruins/main/art/gallery/neroruins_gallery_12_expedition_keys.png)

There are five keys, one for each tier. A higher tier has more rooms, tougher guardians and better loot.

| Key | Made from |
| --- | --- |
| Expedition Key I | 1 Amethyst Shard, 3 Nero Alloy Plates, 1 data shard |
| Expedition Key II | Key I, 1 data shard, 2 Nero Alloy Plates, 1 Block of Amethyst |
| Expedition Key III | Key II, 1 data shard, 2 Starsteel Ingots, 1 Void Crystal Shard |
| Expedition Key IV | Key III, 2 data shards, 2 Starsteel Ingots, 1 Void Crystal |
| Expedition Key V | Key IV, 3 data shards, 2 Starsteel Ingots, 2 Void Crystals |

Crafting uses up the data shards, even ones you have not read. Read them first if you want the log.

A key you craft leads to an unknown site. A key you **win** already knows its site, and its tooltip lists the twists you
will meet.

## Open a site

1. Use a key on the core or on any frame. The key is used up.
2. Wait a few moments while the site takes shape. Then the opening fills with light.
3. Walk through. Your friends can follow: the first players to enter fill the party, which holds **4** by default,
   counting whoever used the key.

![An open tier 1 gate](https://raw.githubusercontent.com/Neroland/neroruins/main/art/sites/gate_tier_1.png)

Use the core with an empty hand at any time to see the tier, the party and the minutes left. A gate leads to one site at
a time, and you can have one site of your own open at a time. Keys do nothing on Peaceful.

## Inside

![The first room of a sealed site](https://raw.githubusercontent.com/Neroland/neroruins/main/art/sites/room_entry.png)

You start beside a gate that always leads home. From there you fight and think your way through **4 to 8** rooms, one more
for each tier. Guard rooms and puzzle rooms take turns, and each one unlocks the next. The walls cannot be broken.

| Room | What opens the way on |
| --- | --- |
| Guard room (three kinds) | Beat every Sentinel |
| Glyph room | Enter the glyphs you find in the room |
| Conduit room | Turn the conduits until power reaches the lock |
| Resonance room | Tune the pylons to the crystal's colour |
| Ballast room | Put the right number of items on every plate; a chest holds 64 Latticework to use |
| Keycard room | Claim the Survey Keycard from the cache and use it on the reader |

![A guard room](https://raw.githubusercontent.com/Neroland/neroruins/main/art/sites/room_guard_a.png)

![The conduit room](https://raw.githubusercontent.com/Neroland/neroruins/main/art/sites/room_conduit.png)

![The resonance room](https://raw.githubusercontent.com/Neroland/neroruins/main/art/sites/room_resonance.png)

[Puzzles](Puzzles.md) explains each puzzle. No site uses the same one twice.

### Side rooms

Side rooms are optional and hold an extra cache. There is one at tier 1, two at tiers 2 and 3, and three at tiers 4 and 5.

- **Treasure room**: walk in and claim it.
- **Relic room**: a [relic socket](Puzzles.md#the-six-puzzle-types) guards the cache. Bring one of the nine relics; you
  get it back.
- **Timed room**: only with the Timed vault twist.

![A treasure room](https://raw.githubusercontent.com/Neroland/neroruins/main/art/sites/room_treasure.png)

### Twists

Each site has one twist at tiers 1 and 2, and two from tier 3.

| Twist | What it does |
| --- | --- |
| Low gravity | You jump higher and fall slowly |
| Darkness | The dark closes in on you |
| More Sentinels | Every guard room holds about half as many again |
| Timed vault | One side room's cache falls apart 75 seconds after somebody first walks in |

### Tiers

| Tier | Rooms before the Warden | Side rooms | Twists | Sentinels in a guard room |
| --- | --- | --- | --- | --- |
| 1 | 4 | 1 | 1 | 3 Mk I |
| 2 | 5 | 2 | 1 | 3 Mk I |
| 3 | 6 | 2 | 2 | 4 Mk II |
| 4 | 7 | 3 | 2 | 4 Mk II |
| 5 | 8 | 3 | 2 | 5 Mk III |

Guardians also gain 20% health and 15% damage for each tier above the first.

## The Warden and your reward

The last room belongs to the [Warden Sentinel](Guardians.md#warden-sentinel). When it falls:

- everyone from the party who is in the site gets a **rolled relic** of the site's tier (see
  [Relic Bench](Relic-Bench.md));
- the big cache opens, with a separate roll for each player in the default [vault mode](Puzzles.md#vault-modes);
- there is a 60% chance that one random player gets a **key one tier higher**, up to tier V;
- a gate home opens in the room. You have **10 minutes** left to collect everything.

![The way out opens when the Warden falls](https://raw.githubusercontent.com/Neroland/neroruins/main/art/sites/way_out.png)

The caches hold data shards, Nero Alloy Plates and loot from the [usual tiers](Vaults-and-Loot.md#loot-tiers). The
Warden's cache adds Void Crystal Shards, Starsteel from tier 2, and rolls for the nine relics from tier 3.

## Time, leaving and coming back

- A site stays open for **60 minutes**. You are warned at 10, 5 and 1 minutes. When time runs out, everyone inside is
  sent back to the gate.
- An empty site closes after **5 minutes**, or 30 seconds once the Warden is beaten.
- Leave any time through the gate in the first room, or with `/neroruins return`. While the site is open you can walk
  back in.
- If you log out inside, you are still there when you come back, or back at your gate if the site has closed.
- Sites survive a server restart.

## If you die

The normal Minecraft rules apply, and after you respawn you are brought back to the gate. Your dropped items stay in the
site and do not disappear while it is open, so you can go back in for them. When the site closes, whatever is left is
kept for you and handed over once you are outside.

Other items left lying in the site go to the player who opened the gate, and so do the contents of chests, chest
minecarts, item frames and armour stands somebody placed there. A thrown trident goes back to its thrower. Pets left inside
come out at the gate. Plain blocks you place are lost. If you are dead when the Warden falls, your relic is handed over at
the gate. Rewards you left in a vault cache because your inventory was full are
kept for you too. Kept items wait for as long as your sealed site record lasts (a year after your last visit by default).

## For servers

Everything can be tuned: the number of open sites, party size, time limits and the Warden's health. See
[Configuration](Configuration.md#sealed-sites). What is stored about players is on the [Privacy](Privacy.md) page.

[Home](Home.md)
