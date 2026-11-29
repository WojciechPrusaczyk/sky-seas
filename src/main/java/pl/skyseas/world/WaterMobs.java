package pl.skyseas.world;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import pl.skyseas.density.LayoutAccess;

// Vanilla water mobs spawn only 13 blocks under the sea level; this ocean is ~80 deep.
public final class WaterMobs {
    private static final int SURFACE_BAND = 13;
    // Biome cells are 4x4x4: water in a narrow canyon may get the rock biome beside it.
    private static final int MAX_LOOKUP = 64;

    private WaterMobs() {
    }

    public static void onSpawnPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getDefaultResult()) {
            return;
        }
        MobCategory category = event.getEntityType().getCategory();
        if (category != MobCategory.WATER_AMBIENT && category != MobCategory.WATER_CREATURE) {
            return;
        }
        MobSpawnType type = event.getSpawnType();
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.CHUNK_GENERATION) {
            return;
        }
        ServerLevelAccessor level = event.getLevel();
        var pos = event.getPos();
        if (pos.getY() >= level.getSeaLevel() - SURFACE_BAND
                || !level.getFluidState(pos).is(FluidTags.WATER)
                || !level.getFluidState(pos.above()).is(FluidTags.WATER)
                || LayoutAccess.get(level.getLevel().getChunkSource().randomState()) == null) {
            return;
        }
        event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.SUCCEED);
    }

    public static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
        MobCategory category = event.getMobCategory();
        if ((category != MobCategory.WATER_AMBIENT && category != MobCategory.WATER_CREATURE)
                || !event.getSpawnerDataList().isEmpty()
                || !(event.getLevel() instanceof ServerLevelAccessor level)) {
            return;
        }
        var pos = event.getPos();
        if (pos.getY() >= level.getSeaLevel() || !level.getFluidState(pos).is(FluidTags.WATER)
                || LayoutAccess.get(level.getLevel().getChunkSource().randomState()) == null) {
            return;
        }
        var up = pos.mutable();
        for (int dy = 4; dy <= MAX_LOOKUP && up.getY() + 4 < level.getSeaLevel(); dy += 4) {
            up.setY(pos.getY() + dy);
            if (!level.getFluidState(up).is(FluidTags.WATER)) {
                return;
            }
            var spawns = level.getBiome(up).value().getMobSettings().getMobs(category);
            if (!spawns.isEmpty()) {
                for (var data : spawns.unwrap()) {
                    event.addSpawnerData(data);
                }
                return;
            }
        }
    }
}
