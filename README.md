# Foliage On Leaves (Minecraft 26.3 — Fabric)

Allows vanilla and modded plants, grasses, ferns, bushes, saplings, mushrooms, nether fungi, and flowers to be placed on top of vanilla and modded leaf blocks — **and** lets spore blossoms, hanging roots, pale hanging moss, cave vines (glow berries), weeping vines, and hanging propagules hang underneath any leaf block — with zero side effects on moss, sculk, recipes, or worldgen.

## Requirements

- **Minecraft:** `26.3`
- **Fabric Loader:** `>=0.20.1`
- **Java:** `25+`
- **Fabric API:** Not required at runtime (universal mod — works on Client, Singleplayer, and Dedicated Server).
- **Mod Menu:** Optional (`>=21.0.0`) — unlocks the in-game configuration screen (supports English & Turkish).

## Features

- **Top-of-Leaf Placement (Vanilla + Modded):**
  - Supports `#minecraft:leaves`, `#foliageonleaves:leaf_surfaces`, config `customLeafBlocks`, and any `LeavesBlock` subclass.
  - Supports vanilla & modded `VegetationBlock`s and `#minecraft:small_flowers` / `#minecraft:flowers` (with structural guards for double-tall upper halves and hanging plants).
- **Under-Leaf Hanging Decoration (Vanilla + Modded):**
  - Hang Spore Blossoms, Hanging Roots, Pale Hanging Moss, Cave Vines (Glow Berries), Weeping Vines, Hanging Mangrove Propagules, modded downward-growing `GrowingPlantBlock`s, and custom blocks via `#foliageonleaves:hangable_under_leaves` or config underneath any leaf block.
- **Automatic Leaf Persistence (`PERSISTENT = true`):**
  - When a player places a plant on top of a leaf or hangs a decoration underneath it, the supporting leaf is automatically marked `PERSISTENT = true` so it will not naturally decay.
- **Decorative Saplings, Mushrooms & Nether Fungi (No Unwanted Growth):**
  - Saplings, Azaleas, Mushrooms, and Nether Fungi stay decorative on leaves without growing into trees/huge mushrooms or spreading via random ticks or bonemeal (bonemeal is not consumed).
  - Normal growth on dirt/podzol/nylium and hanging Mangrove Propagules underneath leaves remain completely unchanged.
- **Full JSON Config + Mod Menu GUI + Server Admin Commands (`config/foliageonleaves.json`):**
  - Every toggle and custom block ID list can be edited directly in `config/foliageonleaves.json`, in-game via Mod Menu (no Cloth Config / YACL required), or live on dedicated servers via `/foliageonleaves status`, `/foliageonleaves reload`, and `/foliageonleaves set <option> <true|false>`.
- **Server-Side-Only Optimized (Vanilla Client Compatible):**
  - Works on dedicated servers without requiring clients to install the mod.
  - Sends hand-swing animation (`InteractionResult.SUCCESS_SERVER`), block placement sound (`ClientboundSoundPacket`), and bonemeal inventory resyncs to vanilla clients when `vanillaClientFeedback` is enabled.
  - Allocation-free hot paths with identity-hashed `ReferenceOpenHashSet<Block>` caches and O(1) random-tick fast rejection.

## Datapack Block Tags

All tags are located under `data/foliageonleaves/tags/block/`:

| Tag | Purpose |
| --- | --- |
| `foliageonleaves:leaf_surfaces` | Extra blocks treated as leaf surfaces (defaults to `#minecraft:leaves`). |
| `foliageonleaves:excluded_leaf_surfaces` | Leaf blocks excluded from supporting plants or hanging decorations. |
| `foliageonleaves:placeable_on_leaves` | Extra blocks explicitly allowed on top of leaves. |
| `foliageonleaves:cannot_place_on_leaves` | Blocks explicitly blocked from being placed on top of leaves. |
| `foliageonleaves:no_growth_on_leaves` | Extra blocks prevented from growing on leaves. |
| `foliageonleaves:hangable_under_leaves` | Extra blocks explicitly allowed to hang underneath leaves. |
| `foliageonleaves:cannot_hang_under_leaves` | Blocks explicitly blocked from hanging underneath leaves. |

## Building & Testing

```bash
./gradlew build
./gradlew runGametest
```

The built mod JAR is output to `build/libs/foliage-on-leaves-1.0.0.jar`.
