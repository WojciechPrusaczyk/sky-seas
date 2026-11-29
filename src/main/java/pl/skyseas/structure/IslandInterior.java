package pl.skyseas.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.worldgen.lithostitched.api.worldgen.placementcondition.PlacementCondition;
import net.minecraft.core.BlockPos;
import pl.skyseas.density.LayoutAccess;
import pl.skyseas.layout.Layout;

public record IslandInterior(int minEdge, int radius) implements PlacementCondition {
    public static final MapCodec<IslandInterior> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(0, 256).fieldOf("min_edge").forGetter(IslandInterior::minEdge),
            Codec.intRange(0, 256).optionalFieldOf("radius", 0).forGetter(IslandInterior::radius)
    ).apply(i, IslandInterior::new));

    @Override
    public boolean test(Context context, BlockPos pos) {
        Layout layout = LayoutAccess.get(context.randomState());
        if (layout == null) {
            return true;
        }
        if (layout.column(pos.getX(), pos.getZ(), Layout.EDGE) < minEdge
                || pos.getY() < layout.column(pos.getX(), pos.getZ(), Layout.BOTTOM)) {
            return false;
        }
        for (int k = 0; radius > 0 && k < Circle.DX.length; k++) {
            if (layout.column(pos.getX() + (int) Math.round(Circle.DX[k] * radius), pos.getZ() + (int) Math.round(Circle.DZ[k] * radius), Layout.EDGE) < 0.0) {
                return false;
            }
        }
        return true;
    }

    @Override
    public MapCodec<? extends PlacementCondition> codec() {
        return CODEC;
    }
}
