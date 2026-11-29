package pl.skyseas.density;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import pl.skyseas.config.WorldParams;
import pl.skyseas.shape.SeabedColumn;

// The interpolated cave mask leaks into the roof (cells are 8 blocks tall); this keeps it solid per block.
public record RoofGuardFunction(DensityFunction input, DensityFunction seabed) implements DensityFunction {
    private static final double ROCK = 1.0;

    public static final MapCodec<RoofGuardFunction> DATA_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(RoofGuardFunction::input),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("seabed").forGetter(RoofGuardFunction::seabed)
    ).apply(i, RoofGuardFunction::new));
    private static final KeyDispatchDataCodec<RoofGuardFunction> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);

    @Override
    public double compute(FunctionContext ctx) {
        double v = input.compute(ctx);
        if (v < ROCK && SeabedColumn.inRoof(WorldParams.current(), seabed.compute(ctx))) {
            return ROCK;
        }
        return v;
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        input.fillArray(array, provider);
        for (int i = 0; i < array.length; i++) {
            if (array[i] < ROCK) {
                FunctionContext ctx = provider.forIndex(i);
                if (SeabedColumn.inRoof(WorldParams.current(), seabed.compute(ctx))) {
                    array[i] = ROCK;
                }
            }
        }
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new RoofGuardFunction(input.mapAll(visitor), seabed.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return input.minValue();
    }

    @Override
    public double maxValue() {
        return Math.max(input.maxValue(), ROCK);
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
