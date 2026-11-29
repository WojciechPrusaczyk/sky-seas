package pl.skyseas.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.worldgen.lithostitched.api.worldgen.placementcondition.PlacementCondition;
import net.minecraft.core.BlockPos;
import pl.skyseas.density.LayoutAccess;
import pl.skyseas.density.SeabedHeightFunction;
import pl.skyseas.layout.Layout;
import pl.skyseas.world.WorldAccess;

// Vanilla puts a wreck at the mean ocean floor heightmap: hanging over a rough seabed, or on a sky island above it.
public record FlatSeabed(double maxDrop, int radius) implements PlacementCondition {
    public static final MapCodec<FlatSeabed> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(0.0, 384.0).fieldOf("max_drop").forGetter(FlatSeabed::maxDrop),
            Codec.intRange(0, 256).fieldOf("radius").forGetter(FlatSeabed::radius)
    ).apply(i, FlatSeabed::new));

    @Override
    public boolean test(Context context, BlockPos pos) {
        Layout layout = LayoutAccess.get(context.randomState());
        SeabedHeightFunction seabed = LayoutAccess.seabed(context.randomState());
        if (layout == null || seabed == null) {
            return true;
        }
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int k = -1; k < Circle.DX.length; k++) {
            int x = pos.getX() + (k < 0 ? 0 : (int) Math.round(Circle.DX[k] * radius));
            int z = pos.getZ() + (k < 0 ? 0 : (int) Math.round(Circle.DZ[k] * radius));
            // climateColumn sees per-block forms too; column() only the large ones.
            if (layout.climateColumn(x, z, Layout.CLIMATE_TYPE) != Layout.NO_CLIMATE) {
                return false;
            }
            double h = WorldAccess.seabedHeight(seabed, x, z);
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        return max - min <= maxDrop;
    }

    @Override
    public MapCodec<? extends PlacementCondition> codec() {
        return CODEC;
    }
}
