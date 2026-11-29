package pl.skyseas.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

// No randomness: other worlds place exactly what vanilla places.
public final class OutsideSkySeas extends PlacementFilter {
    public static final MapCodec<OutsideSkySeas> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            RegistryCodecs.homogeneousList(Registries.BIOME).optionalFieldOf("biomes").forGetter(m -> m.biomes)
    ).apply(i, OutsideSkySeas::new));

    private final Optional<HolderSet<Biome>> biomes;

    public OutsideSkySeas(Optional<HolderSet<Biome>> biomes) {
        this.biomes = biomes;
    }

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        if (WorldAccess.layout(ctx.getLevel()) == null) {
            return true;
        }
        return biomes.isPresent() && !biomes.get().contains(ctx.getLevel().getBiome(pos));
    }

    @Override
    public PlacementModifierType<?> type() {
        return SkySeasWorldgen.OUTSIDE_SKY_SEAS.get();
    }
}
