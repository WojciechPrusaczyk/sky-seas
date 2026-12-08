package pl.skyseas.structure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import pl.skyseas.density.LayoutAccess;
import pl.skyseas.layout.Layout;
import pl.skyseas.layout.RegionLayout;

// One candidate per sky island, in the chunk holding its centre. Not found by /locate (vanilla only searches random_spread).
public final class SkyIslandPlacement extends StructurePlacement {
    public static final MapCodec<SkyIslandPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> placementCodec(i).apply(i, SkyIslandPlacement::new));
    public static final StructurePlacementType<SkyIslandPlacement> TYPE = () -> CODEC;

    private SkyIslandPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusion) {
        super(locateOffset, method, frequency, salt, exclusion);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        Layout layout = LayoutAccess.get(state.randomState());
        return layout != null && islandChunk(layout, chunkX, chunkZ);
    }

    public static boolean islandChunk(Layout layout, int chunkX, int chunkZ) {
        int x = (chunkX << 4) + 8;
        int z = (chunkZ << 4) + 8;
        RegionLayout r = layout.regionAt(x, z);
        int b = r.bucket(x, z);
        for (int k = r.skyStart(b), end = r.skyEnd(b); k < end; k++) {
            int i = r.skyItem(k);
            if (r.type[i] != RegionLayout.CONTINENT && r.type[i] != RegionLayout.SKY_BRIDGE && (r.flags[i] & RegionLayout.FLAG_DETAIL) == 0
                    && r.cx[i] >> 4 == chunkX && r.cz[i] >> 4 == chunkZ) {
                return true;
            }
        }
        return false;
    }

    @Override
    public StructurePlacementType<?> type() {
        return TYPE;
    }
}
