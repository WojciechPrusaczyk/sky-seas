# Changelog

## 1.1.3 (Minecraft 1.21.1, NeoForge 21.1)

Changes since 1.1.2. Generation changed (`generatorVersion` 45) only with biome mods; vanilla biomes generate as in 1.1.2.

- Biomes O' Plenty and other mods' overworld biomes get underground water and lava springs below the seabed.

## 1.1.2 (Minecraft 1.21.1, NeoForge 21.1)

Changes since 1.1.1. Generation changed (`generatorVersion` 44): start new worlds; old ones keep working, with possible seams next to old chunks.

- Small and medium sky islands get land structures: each island has one candidate (`skyseas:sky_islands` structure set) for igloos, swamp huts, pyramids, outposts, trail ruins and ruined portals.
- Island interior conditions scale with structure size instead of one threshold for all.
- Aquamirae shipwrecks also need a flat seabed (`#skyseas:requires_flat_seabed`).
- No more "Creating a MAX function" warning spam in the log.
- Biome lookups outside terrain generation (mods sampling biomes, structure checks) about 2× cheaper.

## 1.1.1 (Minecraft 1.21.1, NeoForge 21.1)

Changes since 1.0.0. Generation changed (`generatorVersion` 43): start new worlds; old ones keep working, with possible seams next to old chunks.

- Caves under the seabed are mostly dry instead of flooded to sea level.
- Shipwrecks only on a flat seabed with no island above (no more floating wrecks).
- Hallelujah clusters are tighter and their peaks spread from just above the sea to the sky limit.
- An island under another one keeps its own biome and gets trees, grass and flowers underneath.
- Other worlds (Default, modded dimensions) are no longer changed by the mod; 1.0.0 doubled kelp and seagrass there.
- Biome generation about 3× faster.
- Strongholds use vanilla terrain adaptation again.
- Config errors are reported at load with the key name; old worlds get defaults for new parameters.
- New config keys: `hallelujahClusterScale`, `hallelujahBandSpread`.

## 1.0.0 (Minecraft 1.21.1, NeoForge 21.1)

First release.
