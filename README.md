# Sky Seas

![Sky Seas](art/Icon.png)

A world type for Minecraft 1.21.1 (NeoForge): floating islands above a deep ocean. It extends the vanilla generator, so vanilla biomes, structures and most worldgen mods keep working.

## The world

- **Sky:** continents, archipelagos, floating mountains, rock bridges and hanging spires between Y 100 and 300, with rivers and waterfalls.
- **Ocean:** 45–105 blocks deep, with canyons, trenches, volcanoes, seamounts, ocean islands, atolls, cenotes and blue holes.
- **Underground:** caves under the seabed; strongholds, mineshafts, trial chambers and ancient cities are buried there.
- **Distance:** the world gets wilder up to about 8000 blocks from spawn.
- **Spawn:** a large continent at 0,0, with an archipelago, floating mountains, a reef and a cenote island within 1000 blocks.

## Installation

Requires [Lithostitched](https://modrinth.com/mod/lithostitched) 1.7.7+. [Create](https://modrinth.com/mod/create) is optional (zinc ore on islands).

- **Server:** put the jar and Lithostitched in `mods`, set `level-type=skyseas\:sky_seas` in `server.properties` before creating the world. Players can join without the mod.
- **Singleplayer:** install both mods, choose **World Type: Sky Seas** when creating a world.

New worlds only. Other worlds are left vanilla, except trial chambers, which start a little lower (Y −46 to −40).

## Configuration

`config/skyseas-common.toml` holds all generator parameters. A world freezes the values it was created with in `<world>/skyseas/params.json`; `allowParamChange = true` applies new ones once (expect seams at old chunks).

## Commands

`/skyseas` (operators): `info`, `locate <form>`, `map`, `census`, `audit structures`, `bench`, `flythrough`. The last three generate many chunks: use them on a test server.

## Compatibility

- Mods that add biomes or structures to the overworld generally work (tested with Biomes O' Plenty). Mods that replace overworld terrain (e.g. Terralith) are not supported.
- Structures that end up over the void can be added to `#skyseas:requires_island_interior` (or `_small`, `_medium`, `_large`) with a data pack; shipwrecks that float go in `#skyseas:requires_flat_seabed`.
- Land structures can be added to sky islands via the `skyseas:sky_islands` structure set (e.g. Lithostitched `add_structure_set_entries`). `/locate` does not find structures placed by this set.
- Distant Horizons 3.3.3 and Chunky crash together on world load (not caused by Sky Seas): pregenerate with Chunky first, then add Distant Horizons.

## Building

Java 21: `./gradlew build` (jar in `build/libs/`), `./gradlew test`, `./gradlew runGameTestServer`.

## Credits

Made by Wojciech Prusaczyk, with help from Claude (Anthropic).

## License

[MIT](LICENSE)
