package pl.skyseas.world;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import pl.skyseas.layout.Layout;

// Vanilla vegetation follows the heightmap, i.e. the island above: replay the biome's features on the lower surface.
public final class CoveredVegetationFeature extends Feature<NoneFeatureConfiguration> {
    private static final int STEP = GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();

    public CoveredVegetationFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        Layout layout = WorldAccess.layout(level);
        if (layout == null) {
            return false;
        }
        int x0 = ctx.origin().getX() & ~15;
        int z0 = ctx.origin().getZ() & ~15;
        int none = level.getMinBuildHeight();
        int[] floor = new int[256];
        List<Holder<Biome>> biomes = new ArrayList<>();
        for (int c = 0; c < 256; c++) {
            int x = x0 + (c & 15);
            int z = z0 + (c >> 4);
            floor[c] = none;
            if (layout.climateColumn(x, z, Layout.CLIMATE_LOWER_TOP) == Layout.NO_TOP) {
                continue;
            }
            floor[c] = coveredFloor(level, x, z, (int) layout.climateColumn(x, z, Layout.CLIMATE_SPLIT), none);
            if (floor[c] != none) {
                Holder<Biome> b = level.getBiome(new BlockPos(x, floor[c], z));
                if (!biomes.contains(b)) {
                    biomes.add(b);
                }
            }
        }
        if (biomes.isEmpty()) {
            return false;
        }
        ChunkGenerator generator = ctx.chunkGenerator();
        var registry = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        long seed = random.setDecorationSeed(level.getSeed(), x0, z0);
        BlockPos origin = new BlockPos(x0, none, z0);
        Set<PlacedFeature> done = new HashSet<>();
        boolean placed = false;
        for (Holder<Biome> b : biomes) {
            List<HolderSet<PlacedFeature>> steps = b.value().getGenerationSettings().features();
            if (steps.size() <= STEP) {
                continue;
            }
            for (Holder<PlacedFeature> h : steps.get(STEP)) {
                PlacedFeature pf = h.value();
                if (pf.feature().value().feature() == this || !done.add(pf)) {
                    continue;
                }
                ResourceLocation key = registry.getKey(pf);
                // Stable per feature, unlike the FeatureSorter index.
                random.setFeatureSeed(seed, key == null ? 0 : key.hashCode(), STEP);
                placed |= place(new Covered(level, generator, pf, floor, x0, z0, none), pf, random, origin);
            }
        }
        return placed;
    }

    // PlacedFeature.placeWithContext is private.
    private static boolean place(Covered ctx, PlacedFeature pf, WorldgenRandom random, BlockPos origin) {
        Stream<BlockPos> stream = Stream.of(origin);
        for (PlacementModifier m : pf.placement()) {
            stream = stream.flatMap(p -> m.getPositions(ctx, random, p));
        }
        ConfiguredFeature<?, ?> cf = pf.feature().value();
        boolean[] any = new boolean[1];
        stream.filter(ctx::onFloor).forEach(p -> any[0] |= cf.place(ctx.getLevel(), ctx.generator(), random, p));
        return any[0];
    }

    static int coveredFloor(WorldGenLevel level, int x, int z, int split, int none) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        int stop = level.getSeaLevel();
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        if (surface < split) {
            return none;
        }
        int y = split - 1;
        while (y > stop && !level.getBlockState(pos.setY(y)).isAir()) {
            y--;
        }
        while (y > stop && level.getBlockState(pos.setY(y)).isAir()) {
            y--;
        }
        BlockState s = level.getBlockState(pos.setY(y));
        return y > stop && s.getFluidState().isEmpty() && s.blocksMotion() ? y + 1 : none;
    }

    private static final class Covered extends PlacementContext {
        private final int[] floor;
        private final int x0;
        private final int z0;
        private final int none;

        Covered(WorldGenLevel level, ChunkGenerator generator, PlacedFeature top, int[] floor, int x0, int z0, int none) {
            super(level, generator, Optional.of(top));
            this.floor = floor;
            this.x0 = x0;
            this.z0 = z0;
            this.none = none;
        }

        @Override
        public int getHeight(Heightmap.Types type, int x, int z) {
            int dx = x - x0;
            int dz = z - z0;
            return dx < 0 || dx > 15 || dz < 0 || dz > 15 ? none : floor[dz << 4 | dx];
        }

        boolean onFloor(BlockPos p) {
            int f = getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ());
            return f != none && Math.abs(p.getY() - f) <= 1;
        }
    }
}
