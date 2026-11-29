package pl.skyseas.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.worldgen.lithostitched.api.worldgen.placementcondition.PlacementCondition;
import net.minecraft.core.BlockPos;
import pl.skyseas.density.LayoutAccess;
import pl.skyseas.density.SeabedHeightFunction;
import pl.skyseas.world.WorldAccess;

public record RockAbove(int min, int radius) implements PlacementCondition {
    public static final MapCodec<RockAbove> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(0, 384).fieldOf("min").forGetter(RockAbove::min),
            Codec.intRange(0, 256).optionalFieldOf("radius", 0).forGetter(RockAbove::radius)
    ).apply(i, RockAbove::new));

    @Override
    public boolean test(Context context, BlockPos pos) {
        SeabedHeightFunction seabed = LayoutAccess.seabed(context.randomState());
        if (seabed == null) {
            return true;
        }
        if (WorldAccess.seabedHeight(seabed, pos.getX(), pos.getZ()) - pos.getY() < min) {
            return false;
        }
        for (int k = 0; radius > 0 && k < Circle.DX.length; k++) {
            int x = pos.getX() + (int) Math.round(Circle.DX[k] * radius);
            int z = pos.getZ() + (int) Math.round(Circle.DZ[k] * radius);
            if (WorldAccess.seabedHeight(seabed, x, z) - pos.getY() < min) {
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
