package pl.skyseas.world;

import com.mojang.serialization.Codec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.carver.CanyonCarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CanyonWorldCarver;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.CaveCarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CaveWorldCarver;
import pl.skyseas.density.LayoutAccess;

// Vanilla carvers would cut through the seabed roof and the islands; Sky Seas has its own caves.
public final class GatedCarvers {
    private GatedCarvers() {
    }

    static boolean skySeas(CarvingContext context) {
        return LayoutAccess.get(context.randomState()) != null;
    }

    public static final class Cave extends CaveWorldCarver {
        public Cave(Codec<CaveCarverConfiguration> codec) {
            super(codec);
        }

        @Override
        public boolean carve(CarvingContext context, CaveCarverConfiguration config, ChunkAccess chunk,
                             Function<BlockPos, Holder<Biome>> biomeAccessor, RandomSource random, Aquifer aquifer,
                             ChunkPos chunkPos, CarvingMask carvingMask) {
            return !skySeas(context) && super.carve(context, config, chunk, biomeAccessor, random, aquifer, chunkPos, carvingMask);
        }
    }

    public static final class Canyon extends CanyonWorldCarver {
        public Canyon(Codec<CanyonCarverConfiguration> codec) {
            super(codec);
        }

        @Override
        public boolean carve(CarvingContext context, CanyonCarverConfiguration config, ChunkAccess chunk,
                             Function<BlockPos, Holder<Biome>> biomeAccessor, RandomSource random, Aquifer aquifer,
                             ChunkPos chunkPos, CarvingMask carvingMask) {
            return !skySeas(context) && super.carve(context, config, chunk, biomeAccessor, random, aquifer, chunkPos, carvingMask);
        }
    }
}
